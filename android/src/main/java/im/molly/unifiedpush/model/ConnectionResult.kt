package im.molly.unifiedpush.model

enum class ConnectionResult(private val formatted: String) {
  OK("ok"),
  FORBIDDEN("forbidden"),
  INVALID_UUID("invalid_uuid"),
  INVALID_ENDPOINT("invalid_endpoint"),
  INTERNAL_ERROR("internal_error");

  override fun toString(): String = formatted
}
