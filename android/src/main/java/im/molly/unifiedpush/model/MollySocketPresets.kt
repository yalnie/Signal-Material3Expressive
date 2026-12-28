package im.molly.unifiedpush.model

data class MollySocketPresetServer(
  val name: String,
  val url: String,
  val vapid: String
) {
  fun toMollySocket(): MollySocket = MollySocket.WebServer(vapid, url)
}

object MollySocketPresets {
  val servers: List<MollySocketPresetServer> = listOf(
    MollySocketPresetServer(
      name = "mollysocket.yourdevice.ch",
      url = "https://mollysocket.yourdevice.ch/",
      vapid = "BCZOS0DWB_UtXScLcIUy55p9Nt05YM7LWL7I0nQ-DEmvU-GmLCMsRdulW3aJSV7sEQGMfiB_FEnGoW5JRkM_oDc"
    ),
    MollySocketPresetServer(
      name = "molly.adminforge.de",
      url = "https://molly.adminforge.de/",
      vapid = "BBoyiFlgANegcGbSfdASaPtG-cgy-lEd-DBhWoHuOqI7ETDkt92qQbCRd-xBJUa8EA8sFnKQold2Zut7CwYY0zQ"
    )
  )

  fun findByUrl(url: String): MollySocketPresetServer? {
    return servers.firstOrNull { it.url.trimEnd('/') == url.trimEnd('/') }
  }
}
