use quickpic_cache::verification::trace;
use serde_json::{Value, json};
fn main() -> Result<(), Box<dyn std::error::Error>> {
    let path = std::env::args().nth(1).unwrap_or_else(|| {
        concat!(
            env!("CARGO_MANIFEST_DIR"),
            "/verification/original-art-api29/captured-cases.jsonl"
        )
        .into()
    });
    let raw = std::fs::read_to_string(path)?;
    let mut matched = 0;
    let mut failed = Vec::new();
    for line in raw.lines() {
        let expected: Value = serde_json::from_str(line)?;
        let actual = trace(&expected["input"])?;
        if actual == expected {
            matched += 1;
        } else {
            failed.push(json!({"id":expected["input"]["id"],"expected":expected,"actual":actual}));
        }
    }
    let result = json!({"matched":matched,"mismatches":failed.len(),"original":"actual retained original cache ART API29, two fresh processes","scope":"finite functional/state/callback comparison, not Android native/performance acceptance"});
    println!("{result}");
    if !failed.is_empty() {
        eprintln!("{}", serde_json::to_string(&failed)?);
        std::process::exit(1);
    }
    Ok(())
}
