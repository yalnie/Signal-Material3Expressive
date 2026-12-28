/*
 * Copyright 2026 Signal Messenger, LLC
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package org.signal.network.api

import org.signal.libsignal.internal.CompletableFuture
import org.signal.libsignal.net.AuthStickersService
import org.signal.libsignal.net.BadRequestError
import org.signal.libsignal.net.GetStickerUploadFormsResponse
import org.signal.libsignal.net.RequestResult
import org.whispersystems.signalservice.api.websocket.SignalWebSocket

class StickerApi(private val authWebSocket: SignalWebSocket.AuthenticatedWebSocket) {

  @Suppress("UNCHECKED_CAST")
  suspend fun getStickerUploadForms(numberOfStickers: Int): RequestResult<GetStickerUploadFormsResponse, BadRequestError> {
    return authWebSocket.runCatchingWithChatConnection { connection ->
      AuthStickersService(connection).getStickerUploadForms(numberOfStickers) as CompletableFuture<RequestResult<GetStickerUploadFormsResponse, BadRequestError>>
    }
  }
}
