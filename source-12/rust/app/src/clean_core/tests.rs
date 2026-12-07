use super::*;

#[test]
fn impossible_packet_is_rejected() {
    assert!(wire::Packet::read(&[0; 32]).is_err());
}

#[test]
fn capacity_reports_required_length_without_success() {
    let mut out = [0; 32];
    assert_eq!(wire::output(&mut out, 32, 1, 0, 0, &[1; 9]), wire::NO_SPACE);
    assert_eq!(u32::from_le_bytes(out[8..12].try_into().unwrap()), 41);
}

fn packet(kind: u16, count: usize, seq: u64, rev: u64, body: Vec<u8>) -> Vec<u8> {
    let mut b = vec![0; wire::HEADER + body.len()];
    assert_eq!(output(&mut b, kind, count, seq, rev, &body), OK);
    b
}
fn input(kind: u16, seq: u64, rev: u64, w: &[u64]) -> Vec<u8> {
    packet(kind, w.len(), seq, rev, words(w))
}
fn item(i: u64) -> Item {
    Item {
        image: i,
        version: 11,
        locator: i + 100,
    }
}
fn row(i: u64, album: u64, date: i64, name: &str) -> library::Row {
    library::Row {
        item: item(i),
        album,
        modified: date,
        created: 0,
        title: name.into(),
        folder: format!("Album {album}"),
        uri: format!("content://fixture/{i}"),
        mime: "image/png".into(),
    }
}
fn pass_lib(l: &mut library::LibrarySession, b: &[u8]) -> Result<()> {
    l.submit(Packet::read(b)?)
}
fn add(l: &mut library::LibrarySession, scan: u64, rows: &[library::Row]) -> Result<()> {
    let v: Vec<_> = rows.iter().collect();
    pass_lib(
        l,
        &packet(3, rows.len(), scan, 0, library::pack_rows(&v, &[])),
    )
}
fn code(c: &[Cmd], op: u64) -> Option<Cmd> {
    c.iter().find(|c| c.0[0] == op).copied()
}
fn completion(job: Cmd, frame: u64, status: u64) -> Completion {
    Completion {
        job: job.0[1],
        item: Item {
            image: job.0[2],
            version: job.0[3],
            locator: job.0[4],
        },
        frame,
        generation: job.0[6],
        bytes: 100_000,
        status,
    }
}
fn done(r: &[Completion], rev: u64) -> Vec<u8> {
    packet(
        21,
        r.len(),
        0,
        rev,
        r.iter()
            .flat_map(|r| {
                words(&[
                    r.job,
                    r.item.image,
                    r.item.version,
                    r.item.locator,
                    r.frame,
                    r.generation,
                    r.bytes,
                    r.status,
                ])
            })
            .collect(),
    )
}
fn viewer(reader: bool, mode: u64) -> viewer::ViewerSession {
    viewer::ViewerSession::new(
        1,
        1,
        vec![item(1), item(2), item(3), item(4)],
        1,
        &[reader as u64, mode, 0, 0, 1080, 1600],
    )
    .unwrap()
}
fn step(v: &mut viewer::ViewerSession, event: i32, w: &[u64]) -> Vec<Cmd> {
    v.step(event, Packet::read(&input(22, 0, 1, w)).unwrap())
        .unwrap()
}
fn finish(v: &mut viewer::ViewerSession, r: &[Completion]) -> Vec<Cmd> {
    v.step(viewer::RESULTS, Packet::read(&done(r, 1)).unwrap())
        .unwrap()
}

#[test]
fn length_and_abi_are_checked_before_payload() {
    let b = input(22, 0, 0, &[19]);
    for n in 0..b.len() {
        assert!(Packet::read(&b[..n]).is_err());
    }
    let mut bad = b.clone();
    bad[4] = 24;
    assert!(Packet::read(&bad).is_err());
    let mut bad = b;
    bad[8..12].copy_from_slice(&u32::MAX.to_le_bytes());
    assert!(Packet::read(&bad).is_err());
}
#[test]
fn header_shorter_than_32_is_bad_even_for_empty_body() {
    assert_eq!(output(&mut [0; 31], 1, 0, 0, 0, &[]), BAD_PACKET);
}
#[test]
fn malformed_row_slices_do_not_commit_any_update() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    let (a, b) = (row(1, 1, 30, "one"), row(2, 1, 20, "two"));
    let mut bytes = library::pack_rows(&[&a, &b], &[]);
    bytes[128..132].copy_from_slice(&u32::MAX.to_le_bytes());
    assert_eq!(
        pass_lib(&mut l, &packet(3, 2, 1, 0, bytes)),
        Err(BAD_PACKET)
    );
    assert!(l.pages(1, l.revision).unwrap().is_empty());
}
#[test]
fn malformed_utf8_is_rejected() {
    let a = row(1, 1, 10, "one");
    let mut b = library::pack_rows(&[&a], &[]);
    b[80] = 0xff;
    assert_eq!(
        library::read_rows(&Packet::read(&packet(3, 1, 1, 0, b)).unwrap()),
        Err(BAD_PACKET)
    );
}
#[test]
fn failed_source_does_not_erase_index_and_complete_scan_can_remove() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    add(&mut l, 1, &[row(1, 3, 30, "one"), row(2, 3, 20, "two")]).unwrap();
    pass_lib(&mut l, &input(4, 1, 0, &[])).unwrap();
    pass_lib(&mut l, &input(1, 2, 0, &[9, 0])).unwrap();
    add(&mut l, 2, &[row(1, 3, 35, "one")]).unwrap();
    pass_lib(&mut l, &input(6, 2, 0, &[])).unwrap();
    assert_eq!(l.pages(3, l.revision).unwrap(), [item(1), item(2)]);
    pass_lib(&mut l, &input(1, 3, 0, &[9, 0])).unwrap();
    add(&mut l, 3, &[row(1, 3, 35, "one")]).unwrap();
    pass_lib(&mut l, &input(4, 3, 0, &[])).unwrap();
    assert_eq!(l.pages(3, l.revision).unwrap(), [item(1)]);
}
#[test]
fn sorting_changes_projection_and_not_old_revision() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    add(&mut l, 1, &[row(1, 5, 30, "z"), row(2, 5, 20, "A")]).unwrap();
    let rev = l.revision;
    assert_eq!(l.pages(5, rev).unwrap(), [item(1), item(2)]);
    pass_lib(&mut l, &input(5, 0, 0, &[5, 1])).unwrap();
    assert_eq!(l.pages(5, rev), Err(STALE));
    assert_eq!(l.pages(5, l.revision).unwrap(), [item(2), item(1)]);
}
#[test]
fn poll_no_space_and_multi_page_retry_are_exact() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    let rows: Vec<_> = (1..=128).map(|i| row(i, 1, i as i64, "image")).collect();
    add(&mut l, 1, &rows).unwrap();
    add(&mut l, 1, &[row(129, 1, 3, "also")]).unwrap();
    pass_lib(&mut l, &input(5, 0, 0, &[1, 1])).unwrap();
    let mut short = [0; 32];
    assert_eq!(l.poll(0, &mut short), NO_SPACE);
    assert_eq!(l.seq, 0);
    let mut full = vec![0; u32_at(&short, 8).unwrap() as usize];
    assert_eq!(l.poll(0, &mut full), MORE);
    let p = Packet::read(&full).unwrap();
    assert_eq!(p.seq, 1);
    assert_eq!(p.count, 128);
    assert_eq!(l.poll(0, &mut full), STALE);
    assert_eq!(l.poll(1, &mut full), OK);
    let p = Packet::read(&full).unwrap();
    assert_eq!(p.count, 1);
    assert_eq!(u64_at(p.body, 8).unwrap(), 128);
    assert_eq!(l.poll(2, &mut full), EMPTY);
}
#[test]
fn summary_is_scoped_and_corrupt_summary_cannot_restore() {
    let base = PathBuf::from(env!("CARGO_MANIFEST_DIR")).join("../../target/clean-android-app");
    std::fs::create_dir_all(&base).unwrap();
    let path = base.join(format!("host-summary-{}.bin", std::process::id()));
    let mut l = library::LibrarySession::new(path.clone(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    add(&mut l, 1, &[row(1, 1, 30, "one")]).unwrap();
    pass_lib(&mut l, &input(4, 1, 0, &[])).unwrap();
    let mut n = library::LibrarySession::new(path.clone(), 9);
    pass_lib(&mut n, &input(1, 1, 0, &[9, 1])).unwrap();
    assert_eq!(n.pages(1, n.revision).unwrap(), [item(1)]);
    pass_lib(&mut n, &input(2, 2, 0, &[10, 1])).unwrap();
    assert!(n.pages(1, n.revision).unwrap().is_empty());
    let mut b = std::fs::read(&path).unwrap();
    b[78] ^= 1;
    std::fs::write(&path, b).unwrap();
    let mut n = library::LibrarySession::new(path.clone(), 9);
    pass_lib(&mut n, &input(1, 1, 0, &[9, 1])).unwrap();
    assert!(n.pages(1, n.revision).unwrap().is_empty());
    std::fs::remove_file(path).unwrap();
}
#[test]
fn handle_type_close_and_scope_reset_are_enforced() {
    let b = packet(10, 0, 0, 0, words(&[9]));
    let mut out = [0; 1024];
    let lib = open(1, 0, Packet::read(&b).unwrap(), &mut out).unwrap();
    let t = input(11, 0, 0, &[65536]);
    assert_eq!(
        open(2, lib, Packet::read(&t).unwrap(), &mut out[..31]),
        Err(BAD_PACKET)
    );
    let th = open(2, lib, Packet::read(&t).unwrap(), &mut out).unwrap();
    assert!(th > lib);
    assert_eq!(library_poll(th, 0, 0, &mut out), Err(BAD_PACKET));
    library_submit(lib, Packet::read(&input(2, 1, 0, &[10, 0])).unwrap()).unwrap();
    assert_eq!(
        thumb_step(
            th,
            Packet::read(&view(1, 0, 0, 0, 0, &[])).unwrap(),
            &mut out,
            false
        ),
        Err(STALE)
    );
    assert_eq!(close(lib), Ok(OK));
    assert_eq!(close(lib), Ok(OK));
    assert_eq!(library_poll(th, 0, 0, &mut out), Err(CLOSED));
}
fn view(rev: u64, d: i64, state: u64, first: u64, end: u64, items: &[Item]) -> Vec<u8> {
    let mut b = words(&[d as u64, state, 128, 0, 2, first, end]);
    for k in items {
        b.extend(words(&[k.image, k.version, k.locator]));
    }
    packet(20, items.len(), 0, rev, b)
}
#[test]
fn thumb_direction_and_visible_window_precede_prefetch() {
    let i = [item(1), item(2), item(3), item(4)];
    let mut t = thumbs::ThumbnailController::new(1, 200000);
    let b = view(1, -1, 2, 1, 3, &i);
    let cmds = t.window(Packet::read(&b).unwrap()).unwrap();
    assert_eq!(cmds.iter().map(|c| c.0[2]).collect::<Vec<_>>(), [3, 2]);
    let b = view(2, 1, 0, 0, 1, &i);
    let cmds = t.window(Packet::read(&b).unwrap()).unwrap();
    assert_eq!(code(&cmds, CANCEL).unwrap().0[2], 3);
    assert_eq!(code(&cmds, DECODE).unwrap().0[2], 1);
}
#[test]
fn thumb_lru_evicts_by_bytes_and_duplicate_completion_is_noop() {
    let i = [item(1), item(2), item(3)];
    let mut t = thumbs::ThumbnailController::new(1, 150000);
    let b = view(1, 1, 1, 0, 3, &i);
    let cs = t.window(Packet::read(&b).unwrap()).unwrap();
    let a = completion(cs[0], 90, 1);
    let b = completion(cs[1], 91, 1);
    assert!(code(&t.done(vec![a]), PRESENT).is_some());
    let next = t.done(vec![a, b]);
    assert_eq!(code(&next, DROP).unwrap().0[5], 90);
    assert_eq!(code(&next, PRESENT).unwrap().0[5], 91);
    assert!(t.done(vec![a, b]).is_empty());
}
#[test]
fn thumb_late_result_is_dropped_and_job_not_released_twice() {
    let i = [item(1), item(2)];
    let mut t = thumbs::ThumbnailController::new(1, 1000000);
    let cs = t
        .window(Packet::read(&view(1, 1, 1, 0, 1, &i)).unwrap())
        .unwrap();
    t.window(Packet::read(&view(2, 1, 1, 1, 2, &i)).unwrap())
        .unwrap();
    let a = completion(cs[0], 15, 1);
    let next = t.done(vec![a]);
    assert_eq!(code(&next, DROP).unwrap().0[5], 15);
    assert!(t.done(vec![a]).is_empty());
}
#[test]
fn thumb_no_space_does_not_issue_or_consume_jobs() {
    let mut out = [0; 512];
    let l = open(
        1,
        0,
        Packet::read(&packet(10, 0, 0, 0, words(&[9]))).unwrap(),
        &mut out,
    )
    .unwrap();
    let h = open(
        2,
        l,
        Packet::read(&input(11, 0, 0, &[100000])).unwrap(),
        &mut out,
    )
    .unwrap();
    let b = view(1, 1, 0, 0, 1, &[item(1)]);
    assert_eq!(
        thumb_step(h, Packet::read(&b).unwrap(), &mut out[..32], false),
        Ok(NO_SPACE)
    );
    assert_eq!(
        thumb_step(h, Packet::read(&b).unwrap(), &mut out, false),
        Ok(OK)
    );
    assert_eq!(u64_at(&out, 40).unwrap(), 1);
    let c = Cmd([DECODE, 1, 1, 11, 101, 0, 1, 128]);
    let d = done(&[completion(c, 42, 1)], 1);
    assert_eq!(
        thumb_step(h, Packet::read(&d).unwrap(), &mut out[..32], true),
        Ok(NO_SPACE)
    );
    assert_eq!(
        thumb_step(h, Packet::read(&d).unwrap(), &mut out, true),
        Ok(OK)
    );
    assert_eq!(
        (u64_at(&out, 32).unwrap(), u64_at(&out, 72).unwrap()),
        (PRESENT, 42)
    );
    close(l).unwrap();
}
#[test]
fn viewer_open_preview_and_upgrade_timer() {
    let mut v = viewer(false, 0);
    let cs = v.initial(500, &[(item(1), 91)]);
    assert_eq!(code(&cs, PRESENT).unwrap().0[5], 91);
    assert!(code(&cs, DECODE).is_none());
    assert_eq!(code(&cs, WAKE).unwrap().0[7], 500 + viewer::DEADLINE);
    assert!(step(&mut v, viewer::TIMER, &[500, 1]).is_empty());
    let cs = step(&mut v, viewer::TIMER, &[500 + viewer::DEADLINE, 1]);
    assert_eq!(cs.iter().filter(|c| c.0[0] == DECODE).count(), 2);
}
#[test]
fn viewer_fast_taps_accumulate_and_old_results_cannot_overlay() {
    let mut v = viewer(false, 0);
    v.initial(0, &[(item(1), 91)]);
    let a = step(&mut v, viewer::TAP, &[100, 8000, 5000]);
    let b = step(&mut v, viewer::TAP, &[200, 8000, 5000]);
    let c = step(&mut v, viewer::TAP, &[300, 8000, 5000]);
    assert_eq!(code(&c, TARGET).unwrap().0[2], 4);
    let a = completion(code(&a, DECODE).unwrap(), 92, 1);
    let b = completion(code(&b, DECODE).unwrap(), 93, 1);
    let c = completion(code(&c, DECODE).unwrap(), 94, 1);
    let cs = finish(&mut v, &[b, c, a, b]);
    assert_eq!(cs.iter().filter(|c| c.0[0] == DROP).count(), 2);
    assert_eq!(code(&cs, PRESENT).unwrap().0[2], 4);
    assert!(finish(&mut v, &[a, b, c]).is_empty());
}
#[test]
fn reader_requires_complete_target_sampling_and_reverse_can_cancel() {
    let mut v = viewer(true, 2);
    let a = v.initial(0, &[(item(1), 91)]);
    assert!(code(&a, PRESENT).is_none());
    let a = completion(code(&a, DECODE).unwrap(), 92, 2);
    assert_eq!(code(&finish(&mut v, &[a]), PRESENT).unwrap().0[7], 4);
    let b = step(&mut v, viewer::TURN, &[10, 1]);
    assert_eq!(code(&b, TARGET).unwrap().0[2], 2);
    let c = step(&mut v, viewer::TURN, &[20, u64::MAX]);
    assert!(code(&c, CANCEL).is_some());
    assert!(code(&c, DECODE).is_none());
    let late = finish(&mut v, &[completion(code(&b, DECODE).unwrap(), 93, 2)]);
    assert_eq!(code(&late, DROP).unwrap().0[5], 93);
    let b = step(&mut v, viewer::TURN, &[30, 1]);
    let d = completion(code(&b, DECODE).unwrap(), 94, 3);
    assert!(code(&finish(&mut v, &[d]), PRESENT).is_none());
}
#[test]
fn reader_rejects_locator_mismatch_and_then_accepts_real_completion() {
    let mut v = viewer(true, 1);
    let a = code(&v.initial(0, &[]), DECODE).unwrap();
    let mut bad = completion(a, 93, 2);
    bad.item.locator = 1000;
    assert!(code(&finish(&mut v, &[bad]), DROP).is_some());
    assert!(code(&finish(&mut v, &[completion(a, 94, 2)]), PRESENT).is_some());
}
#[test]
fn reader_pause_discards_late_result_and_resume_reissues() {
    let mut v = viewer(true, 0);
    let a = code(&v.initial(0, &[]), DECODE).unwrap();
    assert!(code(&step(&mut v, viewer::PAUSE, &[]), CANCEL).is_some());
    assert!(code(&finish(&mut v, &[completion(a, 15, 1)]), PRESENT).is_none());
    assert!(code(&step(&mut v, viewer::RESUME, &[100]), DECODE).is_some());
}
#[test]
fn reader_zone_flip_and_drag_boundary() {
    let mut v = viewer(false, 0);
    v.initial(0, &[(item(1), 91)]);
    assert!(step(&mut v, viewer::DRAG_COMMIT, &[1, u64::MAX]).is_empty());
    let points = [
        ((1000, 1000), (9000, 9000)),
        ((1000, 9000), (9000, 9000)),
        ((1000, 1000), (1000, 9000)),
        ((9000, 1000), (9000, 9000)),
        ((1000, 5000), (9000, 5000)),
        ((5000, 1000), (5000, 9000)),
    ];
    for (layout, ((px, py), (nx, ny))) in points.into_iter().enumerate() {
        assert_eq!(viewer::tap(layout as u64, false, px, py), -1);
        assert_eq!(viewer::tap(layout as u64, true, px, py), 1);
        assert_eq!(viewer::tap(layout as u64, false, nx, ny), 1);
    }
    assert_eq!(viewer::tap(1, false, 1000, 2000), 0);
    assert_eq!(viewer::tap(4, false, 1000, 2000), 0);
    assert_eq!(viewer::tap(2, false, 9000, 5000), 0);

    assert_eq!(viewer::tap(0, false, 5000, 5000), 0);
}

#[test]
fn task305_slideshow_uses_reader_pipeline_and_starts_interval_on_draw() {
    let mut v = viewer(true, 0);
    let first = code(&v.initial(9, &[]), DECODE).unwrap();
    assert!(code(&finish(&mut v, &[completion(first, 81, 1)]), PRESENT).is_some());
    let scheduled = code(&step(&mut v, 13, &[100, 7, 0]), 8).unwrap().0[7];
    assert_eq!(scheduled, 7_000_000_100);
    assert!(step(&mut v, 14, &[scheduled - 1, scheduled]).is_empty());
    let turn = step(&mut v, 14, &[scheduled, scheduled]);
    let job = code(&turn, DECODE).unwrap();
    assert_eq!(job.0[7] & 255, 2);
    assert_eq!(code(&turn, TARGET).unwrap().0[7], 1);
    assert!(code(&turn, PRESENT).is_none());
    let ready = finish(&mut v, &[completion(job, 82, 1)]);
    assert!(code(&ready, PRESENT).is_some());
    assert!(code(&ready, 8).is_none());
    let drawn = scheduled + 50;
    let armed = step(&mut v, 15, &[drawn, 1, job.0[6]]);
    assert_eq!(code(&armed, 8).unwrap().0[7], drawn + 7_000_000_000);
    assert!(step(&mut v, 15, &[drawn + 1, 1, job.0[6]]).is_empty());
    assert_eq!(
        code(&step(&mut v, 13, &[drawn + 2, 0, 0]), 8).unwrap().0[7],
        0
    );
}

#[test]
fn task305_disabled_tap_leaves_turns_to_existing_gestures() {
    let mut v = viewer(false, 0);
    v.initial(0, &[]);
    step(&mut v, viewer::SET_MODE, &[1, 0, 0, 6, 0, 1080, 1600]);
    assert!(step(&mut v, viewer::TAP, &[2, 9000, 5000]).is_empty());
    assert_eq!(
        code(&step(&mut v, viewer::DRAG_COMMIT, &[3, 1]), TARGET)
            .unwrap()
            .0[7],
        1
    );
}

#[test]
fn task305_created_modified_and_name_are_independent() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    let mut a = row(1, 3, 90, "Zulu");
    let mut b = row(2, 3, 10, "Alpha");
    a.created = 10;
    b.created = 50;
    let missing = row(3, 3, 70, "Missing");
    add(&mut l, 1, &[a, b, missing]).unwrap();
    for (order, expected) in [
        (1, [2, 3, 1]),
        (2, [1, 3, 2]),
        (3, [2, 1, 3]),
        (4, [1, 2, 3]),
        (5, [1, 3, 2]),
        (6, [2, 3, 1]),
    ] {
        pass_lib(&mut l, &input(5, 0, 0, &[3, order])).unwrap();
        let pages = l.pages(3, l.revision).unwrap();
        assert_eq!(pages.iter().map(|i| i.image).collect::<Vec<_>>(), expected);
    }
}

#[test]
fn task305_folder_arrivals_insert_before_baseline_and_returning_folders_get_new_generation() {
    let mut l = library::LibrarySession::new(PathBuf::new(), 9);
    let a = row(1, 1, 50, "A");
    let b = row(2, 2, 40, "B");
    let c = row(3, 3, 30, "C");
    fn folders(l: &mut library::LibrarySession) -> Vec<u64> {
        let mut buf = vec![0; 8192];
        assert_eq!(l.poll(l.seq, &mut buf), OK);
        let p = Packet::read(&buf).unwrap();
        (0..p.count)
            .map(|i| u64_at(p.body, 24 + 80 * i + 24).unwrap())
            .collect()
    }
    pass_lib(&mut l, &input(5, 0, 0, &[0, 9])).unwrap();
    pass_lib(&mut l, &input(1, 1, 0, &[9, 0])).unwrap();
    add(&mut l, 1, &[a.clone()]).unwrap();
    pass_lib(&mut l, &input(4, 1, 0, &[])).unwrap();
    assert_eq!(folders(&mut l), [1]);
    pass_lib(&mut l, &input(1, 2, 0, &[9, 0])).unwrap();
    add(&mut l, 2, &[a.clone(), b.clone()]).unwrap();
    assert_eq!(folders(&mut l), [2, 1]);
    pass_lib(&mut l, &input(4, 2, 0, &[])).unwrap();
    pass_lib(&mut l, &input(1, 3, 0, &[9, 0])).unwrap();
    add(&mut l, 3, &[a, c.clone()]).unwrap();
    pass_lib(&mut l, &input(4, 3, 0, &[])).unwrap();
    assert_eq!(folders(&mut l), [3, 1]);
    pass_lib(&mut l, &input(1, 4, 0, &[9, 0])).unwrap();
    add(&mut l, 4, &[b, c]).unwrap();
    assert_eq!(folders(&mut l), [2, 3, 1]);
}
#[test]
fn viewer_no_space_does_not_replay_turn() {
    let mut out = [0; 4096];
    let lib = open(
        1,
        0,
        Packet::read(&packet(10, 0, 0, 0, words(&[9]))).unwrap(),
        &mut out,
    )
    .unwrap();
    library_submit(lib, Packet::read(&input(1, 1, 0, &[9, 0])).unwrap()).unwrap();
    let a = row(1, 3, 30, "a");
    let b = row(2, 3, 20, "b");
    let c = row(3, 3, 10, "c");
    let rows = packet(3, 3, 1, 0, library::pack_rows(&[&a, &b, &c], &[]));
    library_submit(lib, Packet::read(&rows).unwrap()).unwrap();
    library_poll(lib, 0, 0, &mut out).unwrap();
    let rev = u64_at(&out, 24).unwrap();
    let viewer = open(
        3,
        lib,
        Packet::read(&packet(
            12,
            0,
            0,
            rev,
            words(&[3, 1, 0, 1, 0, 0, 0, 640, 900]),
        ))
        .unwrap(),
        &mut out,
    )
    .unwrap();
    let b = input(22, 0, rev, &[200, 1]);
    assert_eq!(
        viewer_step(
            viewer,
            viewer::TURN,
            Packet::read(&b).unwrap(),
            &mut out[..32]
        ),
        Ok(NO_SPACE)
    );
    assert_eq!(
        viewer_step(viewer, viewer::TURN, Packet::read(&b).unwrap(), &mut out),
        Ok(OK)
    );
    let p = Packet::read(&out).unwrap();
    let target = p
        .body
        .chunks_exact(64)
        .find(|c| u64_at(c, 0) == Ok(TARGET))
        .unwrap();
    assert_eq!(u64_at(target, 16), Ok(2));
    assert_eq!(u64_at(target, 48), Ok(2));
    close(lib).unwrap();
}

fn plan(w: &[u64]) -> eink::Plan {
    eink::Plan::parse(Packet::read(&input(50, 0, 0, w)).unwrap()).unwrap()
}
#[test]
fn whole_identity_padded_stride_preserves_alpha() {
    let p = plan(&[2, 2, 2, 2, 12, 12, 0, 1 << 26, 1, 1]);
    let mut actual = [0; 24];
    let source = [
        0, 1, 2, 3, 7, 8, 9, 10, 254, 255, 1, 2, 13, 14, 15, 16, 17, 18, 19, 20, 9, 10, 11, 12,
    ];
    eink::whole(p, &source, &mut actual).unwrap();
    assert_eq!(&actual[..8], &source[..8]);
    assert_eq!(&actual[12..20], &source[12..20]);
    assert_eq!(&actual[8..12], &[0; 4]);
}
#[test]
fn area_and_lanczos_bands_match_whole_for_odd_bounds_and_alpha() {
    for mode in [1, 2] {
        for (h, band) in [(31, 1), (112, 9), (513, 64)] {
            let (sw, dw, dh) = (17, 6, 19);
            let p = plan(&[sw, h, dw, dh, sw * 4, dw * 4, mode, 1 << 26, 1, band]);
            let bytes: Vec<u8> = (0..p.src_size(p.sh))
                .map(|i| ((63 * i + 19 * (i / 113)) % 256) as u8)
                .collect();
            let mut a = vec![0; p.dst_size()];
            let mut b = a.clone();
            eink::whole(p, &bytes, &mut a).unwrap();
            let mut stream = eink::BandJob::begin(p).unwrap();
            assert_eq!(stream.finish(&mut b), Err(STALE));
            assert_eq!(stream.append(1, 1, &bytes), Err(BAD_PACKET));
            for y in (0..p.sh).step_by(p.band) {
                let n = p.band.min(p.sh - y);
                stream
                    .append(y, n, &bytes[p.src_size(y)..p.src_size(y + n)])
                    .unwrap();
            }
            stream.finish(&mut b).unwrap();
            assert_eq!(a, b, "mode {mode}, height {h}, band {band}");
        }
    }
}
#[test]
fn band_abort_disconnects_worker_and_no_output_is_accepted() {
    let p = plan(&[12, 45, 4, 17, 48, 16, 2, 1 << 26, 1, 4]);
    let mut stream = eink::BandJob::begin(p).unwrap();
    assert_eq!(stream.append(0, 4, &[0; 192]), Ok(()));
    assert!(!stream.ready());
    drop(stream);
    let fresh = eink::BandJob::begin(p).unwrap();
    assert_eq!(fresh.next, 0);
}
#[test]
fn invalid_stride_mode_and_format_fail_before_processing() {
    let invalids = [
        [2, 2, 1, 1, 7, 4, 1, 1 << 26, 1, 1],
        [2, 2, 2, 2, 8, 8, 3, 1 << 26, 1, 1],
        [2, 2, 2, 2, 8, 8, 0, 1 << 26, 2, 1],
    ];
    for p in invalids {
        assert_eq!(
            eink::Plan::parse(Packet::read(&input(50, 0, 0, &p)).unwrap()),
            Err(BAD_PACKET)
        );
    }
}

#[test]
fn local_file_rows_stat_only_within_app_owned_root() {
    let base = PathBuf::from(env!("CARGO_MANIFEST_DIR")).join(format!(
        "../../target/clean-android-app/local-source-{}",
        std::process::id()
    ));
    let source = base.join("qpc-local");
    std::fs::create_dir_all(&source).unwrap();
    let trusted = source.join("Test Space.jpg");
    let outside = base.join("not-an-import.jpg");
    std::fs::write(&trusted, b"local").unwrap();
    std::fs::write(&outside, b"outside").unwrap();
    let mut r = row(1, 1, 0, "Test Space.jpg");
    r.uri = format!("file://{}", trusted.display()).replace(' ', "%20");
    local_source::normalize(&mut r, &base.join("qpc-library-v1.bin")).unwrap();
    assert!(r.modified > 0);
    let original = r.item.version;
    r.uri = format!("file://{}", outside.display());
    assert_eq!(
        local_source::normalize(&mut r, &base.join("qpc-library-v1.bin")),
        Err(DENIED)
    );
    assert_eq!(r.item.version, original);
    std::fs::remove_dir_all(base).unwrap();
}

#[test]
fn resample_identity_retries_without_writing_and_requires_live_job() {
    let mut out = [0; 2048];
    let lib = open(
        1,
        0,
        Packet::read(&packet(10, 0, 0, 0, words(&[9]))).unwrap(),
        &mut out,
    )
    .unwrap();
    library_submit(lib, Packet::read(&input(1, 1, 0, &[9, 0])).unwrap()).unwrap();
    let r = row(1, 3, 30, "a");
    let rows = packet(3, 1, 1, 0, library::pack_rows(&[&r], &[]));
    library_submit(lib, Packet::read(&rows).unwrap()).unwrap();
    assert_eq!(library_poll(lib, 0, 0, &mut out), Ok(OK));
    let rev = u64_at(&out, 24).unwrap();
    let viewer = open(
        3,
        lib,
        Packet::read(&packet(
            12,
            0,
            0,
            rev,
            words(&[3, 1, 0, 1, 0, 0, 0, 640, 900]),
        ))
        .unwrap(),
        &mut out,
    )
    .unwrap();
    let encode = input(50, 0, 0, &[2, 1, 2, 1, 8, 8, 0, 1 << 26, 1, 1]);
    let src = [9, 1, 2, 255, 8, 7, 10, 255];
    let mut dst = [0; 8];
    let p = || Packet::read(&encode).unwrap();
    assert_eq!(
        resample(viewer, 11, eink::WHOLE, p(), &src, &mut dst, &mut out),
        Err(STALE)
    );
    assert_eq!(
        resample(viewer, 1, eink::WHOLE, p(), &src, &mut dst, &mut out[..32]),
        Ok(NO_SPACE)
    );
    assert_eq!(dst, [0; 8]);
    assert_eq!(
        resample(viewer, 1, eink::WHOLE, p(), &src, &mut dst, &mut out),
        Ok(OK)
    );
    assert_eq!(src, dst);
    viewer_step(
        viewer,
        viewer::PAUSE,
        Packet::read(&input(22, 0, rev, &[])).unwrap(),
        &mut out,
    )
    .unwrap();
    assert_eq!(
        resample(viewer, 1, eink::WHOLE, p(), &src, &mut dst, &mut out),
        Err(STALE)
    );
    close(lib).unwrap();
}

#[test]
fn removable_volume_locator_is_opaque_but_rejects_traversal() {
    let mut r = row(901, 301, 25, "Card Space.webp");
    r.uri = "qpc-volume://1234-abcd/Pictures/Card%20Space.webp".into();
    let body = library::pack_rows(&[&r], &[]);
    let buf = packet(3, 1, 1, 0, body);
    assert_eq!(
        library::read_rows(&Packet::read(&buf).unwrap()).unwrap(),
        vec![r.clone()]
    );
    for bad in [
        "qpc-volume://1234-abcd/Pictures/%2e%2e/escape.webp",
        "qpc-volume://1234-abcd//escape.webp",
        "qpc-volume://1234-abcd/Android/data/escape.webp",
        "qpc-volume://1234-abcd/file%00.webp",
        "qpc-volume://user@1234-abcd/Pictures/Card.webp",
    ] {
        r.uri = bad.into();
        let buf = packet(3, 1, 1, 0, library::pack_rows(&[&r], &[]));
        assert_eq!(
            library::read_rows(&Packet::read(&buf).unwrap()),
            Err(BAD_PACKET)
        );
    }
}

#[test]
fn confirmed_path_removal_keeps_case_distinct_albums_and_unselected_items() {
    let mut library = library::LibrarySession::new(std::path::PathBuf::new(), 14);
    pass_lib(&mut library, &input(1, 1, 0, &[14, 0])).unwrap();
    let mut rows = [
        row(1, 1, 0, "cover.png"),
        row(2, 2, 0, "nested.png"),
        row(3, 3, 0, "keep.png"),
        row(4, 4, 0, "keep.png"),
        row(5, 4, 0, "selected.png"),
    ];
    for (r, location) in rows.iter_mut().zip([
        "qpc-volume://external_primary/Book/cover.png",
        "qpc-volume://external_primary/Book/nested/nested.png",
        "qpc-volume://external_primary/book/keep.png",
        "qpc-volume://external_primary/BOOK/keep.png",
        "qpc-volume://external_primary/BOOK/selected.png",
    ]) {
        r.uri = location.into();
    }
    add(&mut library, 1, &rows).unwrap();
    let removed = |album: u64, image: u64, exact: &str, prefix: &str| {
        let mut body = words(&[album, image]);
        body.extend((exact.len() as u32).to_le_bytes());
        body.extend(exact.as_bytes());
        body.extend(prefix.as_bytes());
        packet(9, 0, 0, 0, body)
    };
    pass_lib(&mut library, &removed(0, 5, &rows[4].uri, "")).unwrap();
    pass_lib(
        &mut library,
        &removed(1, 1, &rows[0].uri, "qpc-volume://external_primary/Book/"),
    )
    .unwrap();
    let rev = library.revision;
    assert!(library.pages(1, rev).unwrap().is_empty());
    assert!(library.pages(2, rev).unwrap().is_empty());
    assert_eq!(library.pages(3, rev).unwrap(), vec![item(3)]);
    assert_eq!(library.pages(4, rev).unwrap(), vec![item(4)]);
}
