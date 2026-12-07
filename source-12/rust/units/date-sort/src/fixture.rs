//! Auditable verification fixture, not an Android Item/Date Store implementation.
//! Pure input scripts below never read captured expected observations.
#![forbid(unsafe_code)]
use crate::port::{self, Environment, ErrorClass, Kind, Text, Value};
use serde::Deserialize;
use serde_json::{Value as Json, json};
use std::collections::BTreeMap;
#[derive(Clone, Copy, PartialEq, Eq)]
pub enum FaultKind {
    Security,
    Runtime,
    Reflective,
    Error,
    Unsupported,
}
#[derive(Clone)]
pub struct Fault {
    pub kind: FaultKind,
    pub class: String,
    pub message: Option<Text>,
    pub token: u64,
}
impl ErrorClass for Fault {
    fn ignored_reflection(&self) -> bool {
        matches!(
            self.kind,
            FaultKind::Security | FaultKind::Runtime | FaultKind::Reflective
        )
    }
    fn is_unsupported(&self) -> bool {
        self.kind == FaultKind::Unsupported
    }
}
impl Fault {
    pub fn new(kind: FaultKind, class: &str, message: &str) -> Self {
        Self {
            kind,
            class: class.into(),
            message: Some(message.encode_utf16().collect()),
            token: 0,
        }
    }
}
pub trait Names {
    fn compare(
        &mut self,
        natural: bool,
        left: Option<&[u16]>,
        right: Option<&[u16]>,
    ) -> Result<i32, Fault>;
    fn equals_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<bool, Fault>;
    fn compare_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Fault>;
    fn source_class(&mut self, natural: bool) -> Result<String, Fault>;
}
#[derive(Clone, Deserialize)]
struct Input {
    raw_names: Vec<(Option<Text>, Option<Text>)>,
    pairs: Vec<Pair>,
    sequence: Vec<i32>,
    sorts: Vec<Sort>,
}
#[derive(Clone, Deserialize)]
struct Pair {
    suffix: String,
    family: String,
    mode: i32,
    left: ItemSpec,
    right: Option<ItemSpec>,
    repeats: usize,
    same_object: bool,
}
#[derive(Clone, Deserialize)]
struct Sort {
    suffix: String,
    fault_at: usize,
}
#[derive(Clone, Deserialize)]
struct ItemSpec {
    #[serde(rename = "type")]
    kind: String,
    id: String,
    #[serde(default)]
    name: Text,
    #[serde(default)]
    times: Vec<i64>,
    #[serde(default)]
    time: i64,
    #[serde(default)]
    g: i32,
    #[serde(default)]
    d: i32,
    #[serde(default)]
    fault: Option<String>,
    #[serde(default)]
    fail: Option<String>,
}
struct Item {
    spec: ItemSpec,
    path: Text,
    reads: usize,
    fault: Option<Fault>,
}
struct Fixture<'a, N: Names> {
    names: &'a mut N,
    prefix: Text,
    natural: bool,
    backing: bool,
    events: Vec<Json>,
    total_events: usize,
    items: Vec<Item>,
    list: Vec<usize>,
    mtime_calls: usize,
    fault_at: usize,
    planned: Option<Fault>,
    next_token: u64,
    error_ids: BTreeMap<u64, u32>,
}
fn text(value: &str) -> Text {
    value.encode_utf16().collect()
}
fn hex(value: &[u16]) -> String {
    let mut out = String::with_capacity(value.len() * 4);
    for u in value {
        use std::fmt::Write;
        write!(&mut out, "{u:04x}").expect("String write");
    }
    out
}
impl<N: Names> Fixture<'_, N> {
    fn reset(&mut self) {
        self.events.clear();
        self.items.clear();
        self.list.clear();
        self.mtime_calls = 0;
        self.fault_at = 0;
        self.planned = None;
        self.error_ids.clear();
        self.next_token = 0;
    }
    fn fault(&mut self, kind: FaultKind, class: &str, message: &str) -> Fault {
        self.next_token += 1;
        let mut e = Fault::new(kind, class, message);
        e.token = self.next_token;
        e
    }
    fn error(&mut self, error: &mut Fault) -> Json {
        if error.token == 0 {
            self.next_token += 1;
            error.token = self.next_token;
        }
        let next = self.error_ids.len() as u32 + 1;
        let id = *self.error_ids.entry(error.token).or_insert(next);
        json!({"id":id,"class":error.class,"message_utf16":error.message.as_ref().map(|m|hex(m))})
    }
    fn event(&mut self, event: Json) -> Result<(), Fault> {
        self.total_events += 1;
        if self.total_events > 8192 {
            return Err(Fault::new(
                FaultKind::Unsupported,
                "java.lang.AssertionError",
                "event bound",
            ));
        }
        self.events.push(event);
        Ok(())
    }
    fn packet(&self, value: Option<&[u16]>) -> Json {
        match value {
            None => Json::Null,
            Some(value) if value.starts_with(&self.prefix) => {
                json!({"owned_relative_utf16":hex(&value[self.prefix.len()..])})
            }
            Some(value) => json!({"utf16":hex(value)}),
        }
    }
    fn label(&self, item: usize) -> String {
        self.items
            .get(item)
            .map_or_else(|| "null".into(), |item| item.spec.id.clone())
    }
    fn order(&self) -> Json {
        json!(
            self.list
                .iter()
                .map(|item| self.label(*item))
                .collect::<Vec<_>>()
        )
    }
    fn add(&mut self, spec: ItemSpec, key: &str) -> usize {
        let fault = spec.fault.as_ref().map(|kind| {
            if kind == "security" {
                self.fault(
                    FaultKind::Security,
                    "java.lang.SecurityException",
                    "owned metadata SecurityException",
                )
            } else {
                self.fault(
                    FaultKind::Error,
                    "java.lang.AssertionError",
                    "owned metadata Error",
                )
            }
        });
        let mut path = self.prefix.clone();
        path.extend(key.encode_utf16());
        path.push(47);
        path.extend_from_slice(&spec.name);
        let index = self.items.len();
        self.items.push(Item {
            spec,
            path,
            reads: 0,
            fault,
        });
        index
    }
    fn primitive(&mut self, left: Option<&[u16]>, right: Option<&[u16]>) -> Result<i32, Fault> {
        match self.names.compare(self.natural, left, right) {
            Ok(value) => {
                self.event(json!([
                    "original.name",
                    self.packet(left),
                    self.packet(right),
                    value
                ]))?;
                Ok(value)
            }
            Err(mut error) => {
                let packet = self.error(&mut error);
                self.event(json!([
                    "original.name.throw",
                    self.packet(left),
                    self.packet(right),
                    packet
                ]))?;
                Err(error)
            }
        }
    }
    fn factory(&mut self, row: &mut Json, family: &str, mode: i32) -> Result<Kind, Fault> {
        let kind = match family {
            "folder" => Kind::Folder { descending: false },
            "local" => Kind::Local { descending: false },
            "common" => Kind::Common { descending: false },
            _ => Kind::Original(0),
        };
        let kind = port::comparator(self, kind, mode, 1)?;
        row["returned_original_identity"] = json!(matches!(kind, Kind::Original(1)));
        // Source-class labels identify the modeled original policy; no Java
        // comparator object is created by the Rust fixture.
        row["comparator_class"] = json!(match kind {
            Kind::Folder { .. } => "com.alensw.jni.DateSort$FolderDates",
            Kind::Local { .. } => "com.alensw.jni.DateSort$LocalDates",
            Kind::Common { .. } => "com.alensw.jni.DateSort$CommonDates",
            Kind::Original(_) => "org.quickpic.datesortprobe.DateSortSuite$1",
        });
        Ok(kind)
    }
    fn pair(&mut self, mode: &str, spec: &Pair) -> Json {
        self.reset();
        let left = self.add(spec.left.clone(), mode);
        let right = if spec.same_object {
            left
        } else {
            self.add(spec.right.clone().expect("input right"), mode)
        };
        self.list = vec![left, right];
        let mut row =
            json!({"id":format!("{mode}-{}",spec.suffix),"kind":spec.family,"mode":spec.mode});
        let result = (|| {
            let kind = self.factory(&mut row, &spec.family, spec.mode)?;
            let mut values = Vec::new();
            for _ in 0..spec.repeats {
                values.push(self.compared(kind, left, right)?);
            }
            row["results"] = json!(values);
            Ok::<_, Fault>(())
        })();
        if let Err(mut error) = result {
            row["throwable"] = self.error(&mut error);
        }
        row["events"] = json!(self.events);
        row["mtime_calls"] = json!(self.mtime_calls);
        row
    }
    fn sort_case(&mut self, mode: &str, spec: &Sort, sequence: &[i32]) -> Json {
        self.reset();
        let key = format!("{mode}-{}", spec.suffix);
        for n in sequence {
            let item = self.add(
                ItemSpec {
                    kind: "file".into(),
                    id: format!("item{n}"),
                    name: text(&format!("page{n}.jpg")),
                    times: vec![1000],
                    time: 0,
                    g: 0,
                    d: 0,
                    fault: None,
                    fail: None,
                },
                &key,
            );
            self.list.push(item);
        }
        let mut row = json!({"id":key,"source":"original b/l/b ArrayList sort and binarySearch"});
        let result = (|| {
            let kind = self.factory(&mut row, "folder", 3)?;
            if spec.fault_at != 0 {
                self.fault_at = spec.fault_at;
                self.planned = Some(self.fault(
                    FaultKind::Error,
                    "java.lang.AssertionError",
                    "owned one-shot sort metadata Error",
                ));
            }
            row["order_before"] = self.order();
            row["sort_result"] = json!(port::sort(self, kind)?);
            row["order_after"] = self.order();
            self.fault_at = 0;
            let key = self.add(
                ItemSpec {
                    kind: "file".into(),
                    id: "probe".into(),
                    name: text("page10.jpg"),
                    times: vec![1000],
                    time: 0,
                    g: 0,
                    d: 0,
                    fault: None,
                    fail: None,
                },
                &key,
            );
            row["binary_search_result"] = json!(port::binary_search(self, kind, key)?);
            Ok::<_, Fault>(())
        })();
        if let Err(mut error) = result {
            row["throwable"] = self.error(&mut error);
            row["order_after_throw"] = self.order();
        }
        row["events"] = json!(self.events);
        row["mtime_calls"] = json!(self.mtime_calls);
        row
    }
}
impl<N: Names> Environment for Fixture<'_, N> {
    type Item = usize;
    type Error = Fault;
    fn is_file(&self, item: usize) -> bool {
        self.items.get(item).is_some_and(|i| i.spec.kind == "file")
    }
    fn field(&mut self, item: usize, name: &str) -> Result<Value, Fault> {
        let Some(item) = self.items.get(item) else {
            return Ok(Value::Missing);
        };
        Ok(match (item.spec.kind.as_str(), name) {
            ("file" | "plain", "d") => Value::Number(i64::from(item.spec.d)),
            ("file" | "plain", "g") => Value::Number(i64::from(item.spec.g)),
            ("local", "b") => Value::Text(item.spec.name.clone()),
            ("local", "d") => Value::Number(item.spec.time),
            _ => Value::Missing,
        })
    }
    fn call(&mut self, item: usize, name: &str) -> Result<Value, Fault> {
        let Some(item) = self.items.get(item) else {
            return Ok(Value::Missing);
        };
        if item.spec.kind != "common" {
            return Ok(Value::Missing);
        }
        let id = item.spec.id.clone();
        let failure = item.spec.fail.as_deref() == Some(name);
        let time = item.spec.time;
        let label = item.spec.name.clone();
        self.event(json!([format!("common.{name}"), id]))?;
        if failure {
            let mut error = self.fault(
                FaultKind::Reflective,
                "java.lang.AssertionError",
                "owned reflected Error",
            );
            let packet = self.error(&mut error);
            self.event(json!(["common.throw", id, name, packet]))?;
            return Err(error);
        }
        Ok(match name {
            "j" => Value::Missing,
            "i" => Value::Uri {
                scheme: Some(text("content")),
                path: Some(text("/owned")),
            },
            "e" => Value::Number(time),
            "a" => Value::Text(label),
            _ => Value::Missing,
        })
    }
    fn new_file(&mut self, _parent: Option<Text>, _name: Text) -> Result<usize, Fault> {
        Err(self.unsupported("ordinary local/common File not present in initial84 input domain"))
    }
    fn path(&mut self, item: usize) -> Result<Text, Fault> {
        let id = self.label(item);
        self.event(json!(["file.path", id]))?;
        Ok(self.items[item].path.clone())
    }
    fn modified(&mut self, item: usize) -> Result<i64, Fault> {
        let id = self.label(item);
        self.event(json!(["file.absolute", id]))?;
        let (value, permanent) = {
            let item = &mut self.items[item];
            let value = item.spec.times[item.reads.min(item.spec.times.len() - 1)];
            item.reads += 1;
            (value, item.fault.clone())
        };
        self.mtime_calls += 1;
        self.event(json!(["file.mtime", id, value, self.mtime_calls]))?;
        let failure = if self.fault_at == self.mtime_calls {
            self.planned.clone()
        } else {
            permanent
        };
        if let Some(mut error) = failure {
            let packet = self.error(&mut error);
            self.event(json!(["file.mtime.throw", id, packet, self.order()]))?;
            if error.kind == FaultKind::Security {
                return Ok(0);
            }
            return Err(error);
        }
        Ok(value.max(0))
    }
    fn equals_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<bool, Fault> {
        if left.iter().chain(right).all(|c| *c < 128) {
            Ok(left.len() == right.len()
                && left
                    .iter()
                    .zip(right)
                    .all(|(a, b)| (*a as u8).eq_ignore_ascii_case(&(*b as u8))))
        } else {
            self.names.equals_ignore_case(left, right)
        }
    }
    fn name_compare(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Fault> {
        self.primitive(Some(left), Some(right))
    }
    fn compare_ignore_case(&mut self, left: &[u16], right: &[u16]) -> Result<i32, Fault> {
        self.names.compare_ignore_case(left, right)
    }
    fn original_compare(&mut self, token: u64, a: usize, b: usize) -> Result<i32, Fault> {
        if token != 1 {
            return Err(self.unsupported("unknown original comparator lease"));
        }
        self.event(json!(["sentinel", self.label(a), self.label(b)]))?;
        Ok(777)
    }
    fn discard(&mut self, _error: Fault) {}
    fn unsupported(&mut self, scope: &'static str) -> Fault {
        Fault::new(
            FaultKind::Unsupported,
            "java.lang.UnsupportedOperationException",
            scope,
        )
    }
    fn len(&self) -> usize {
        self.list.len()
    }
    fn item(&mut self, index: usize) -> Result<usize, Fault> {
        self.list
            .get(index)
            .copied()
            .ok_or_else(|| self.unsupported("fixture list bounds"))
    }
    fn set_item(&mut self, index: usize, item: usize) -> Result<(), Fault> {
        let Some(slot) = self.list.get_mut(index) else {
            return Err(self.unsupported("fixture list bounds"));
        };
        *slot = item;
        Ok(())
    }
    fn backing_array_available(&self) -> bool {
        self.backing
    }
    fn compared(&mut self, kind: Kind, a: usize, b: usize) -> Result<i32, Fault> {
        self.event(json!(["compare.enter", self.label(a), self.label(b)]))?;
        match port::compare(self, kind, a, b) {
            Ok(value) => {
                self.event(json!(["compare.return", value]))?;
                Ok(value)
            }
            Err(mut error) => {
                let packet = self.error(&mut error);
                self.event(json!(["compare.throw", packet, self.order()]))?;
                Err(error)
            }
        }
    }
}
pub fn run<N: Names>(names: &mut N, prefix: Text, backing: bool) -> Result<Json, Fault> {
    let input: Input =
        serde_json::from_str(include_str!("../verification/inputs.json")).map_err(|_| {
            Fault::new(
                FaultKind::Error,
                "java.lang.AssertionError",
                "input-only fixture parse",
            )
        })?;
    let mut fixture = Fixture {
        names,
        prefix,
        natural: false,
        backing,
        events: Vec::new(),
        total_events: 0,
        items: Vec::new(),
        list: Vec::new(),
        mtime_calls: 0,
        fault_at: 0,
        planned: None,
        next_token: 0,
        error_ids: BTreeMap::new(),
    };
    let mut rows = Vec::new();
    for (natural, mode) in [(false, "collator"), (true, "natural")] {
        fixture.natural = natural;
        let source = fixture.names.source_class(natural)?;
        for (index, (left, right)) in input.raw_names.iter().enumerate() {
            fixture.reset();
            let mut row = json!({"id":format!("{mode}-names-{index}"),"kind":"actual original name comparator","source_class":source,"left":fixture.packet(left.as_deref()),"right":fixture.packet(right.as_deref())});
            match fixture.primitive(left.as_deref(), right.as_deref()) {
                Ok(value) => row["result"] = json!(value),
                Err(mut error) => row["throwable"] = fixture.error(&mut error),
            };
            row["events"] = json!(fixture.events);
            rows.push(row);
        }
        for spec in &input.pairs {
            rows.push(fixture.pair(mode, spec));
        }
        for spec in &input.sorts {
            rows.push(fixture.sort_case(mode, spec, &input.sequence));
        }
    }
    Ok(
        json!({"cases":rows,"case_count":rows.len(),"event_count":fixture.total_events,"core_control_cases":30,"original_name_primitive_cases":54,"native_sort_executed":true,"not_integrated":true,"physical_oom_proven":false}),
    )
}

#[cfg(test)]
mod tests {
    use super::*;
    struct NoNamePrimitive;
    impl Names for NoNamePrimitive {
        fn compare(&mut self, _: bool, _: Option<&[u16]>, _: Option<&[u16]>) -> Result<i32, Fault> {
            panic!("test scope must not need name primitive")
        }
        fn equals_ignore_case(&mut self, _: &[u16], _: &[u16]) -> Result<bool, Fault> {
            panic!("ASCII test scope")
        }
        fn compare_ignore_case(&mut self, _: &[u16], _: &[u16]) -> Result<i32, Fault> {
            panic!("test scope must not need name fallback")
        }
        fn source_class(&mut self, _: bool) -> Result<String, Fault> {
            panic!("not used")
        }
    }
    #[test]
    fn actual_art20_control_cases_without_a_name_primitive() {
        let input: Input = serde_json::from_str(include_str!("../verification/inputs.json"))
            .expect("input-only fixture");
        // Expected observations are used only as assertions in this cfg(test) module.
        let expected: Vec<Json> =
            serde_json::from_str(include_str!("../verification/original-api29-cases.json"))
                .expect("actual ART observations");
        let mut platform = NoNamePrimitive;
        let mut fixture = Fixture {
            names: &mut platform,
            prefix: text("/OWN/"),
            natural: false,
            backing: false,
            events: Vec::new(),
            total_events: 0,
            items: Vec::new(),
            list: Vec::new(),
            mtime_calls: 0,
            fault_at: 0,
            planned: None,
            next_token: 0,
            error_ids: BTreeMap::new(),
        };
        let mut checked = 0;
        for (natural, mode) in [(false, "collator"), (true, "natural")] {
            fixture.natural = natural;
            for spec in &input.pairs {
                if matches!(
                    spec.suffix.as_str(),
                    "descending" | "local-names" | "common-reflected-error"
                ) {
                    continue;
                }
                let actual = fixture.pair(mode, spec);
                let id = actual["id"].as_str().expect("case ID");
                let original = expected
                    .iter()
                    .find(|row| row["id"] == id)
                    .expect("actual original case");
                assert_eq!(&actual, original, "{id}");
                checked += 1;
            }
        }
        assert_eq!(checked, 20);
    }
}
