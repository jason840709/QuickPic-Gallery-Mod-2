//! Pure timestamp projection shared by the legacy raw reader and clean local input.
pub(crate) fn modified_millis(seconds: i64, nanos: i64) -> i64 {
    seconds.wrapping_mul(1000).wrapping_add(nanos / 1_000_000)
}
