# AI Chat for Android

[![Build](https://github.com/manihq/ai-chat-android/actions/workflows/build.yml/badge.svg)](https://github.com/manihq/ai-chat-android/actions/workflows/build.yml)

A ChatGPT-style Android client for the [AI Chat backend](https://github.com/manihq/ai-chat-backend). Users sign up or log in, chat with the AI, and pick up earlier conversations from the sidebar.

**Kotlin · Jetpack Compose · Material 3 · MVVM · Retrofit · DataStore**

## Features

- Register and log in; the JWT is stored with DataStore so you stay logged in
- Chat screen with message bubbles, a typing indicator while the AI replies, and an input bar at the bottom
- Sidebar with your previous chats; tap to reopen, or use the ⋮ menu to rename or delete one (deleting asks first)
- **New chat** button. A chat is saved on the server only once you send its first message, so empty chats don't pile up
- Chats get titled automatically from their first message
- **Copy** button under every AI answer; long-press to select part of a message
- Show/hide toggle on password fields
- Loading indicators everywhere, readable error messages, and the failed message's text is put back in the input
- If the chat list or a chat fails to load, a **Retry** button appears instead of a misleading empty screen
- Expired or invalid token → automatically back to the login screen (a late 401 for an old token never logs out a fresh session)
- Log out from the sidebar
- Light and dark theme; on tablets and in landscape the sidebar stays open

## Run it

### 1. Start the backend

Follow the [backend README](https://github.com/manihq/ai-chat-backend#run-it-locally). In short:

```bash
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```

Set `AI_PROVIDER=mock` in the backend's `.env` if you don't have an OpenAI key yet.

### 2. Point the app at it

The backend URL is read from **`local.properties`** in the project root (Android Studio creates this file; it isn't committed). Add one line:

```properties
# Android emulator → your computer's localhost (this is the default)
api.baseUrl=http://10.0.2.2:8000/

# Real phone on the same Wi-Fi → your computer's LAN IP
# api.baseUrl=http://192.168.1.20:8000/

# Deployed backend
# api.baseUrl=https://chat-api.example.com/
```

If you leave it out, the app uses `http://10.0.2.2:8000/`. Sync Gradle after changing it.

> Debug builds allow plain `http://` so you can use a local server. Release builds require `https://`.
>
> Renaming chats needs a backend with `PATCH /api/conversations/{id}` (ai-chat-backend 1.1 or newer).

### 3. Run

Open the project in Android Studio (Ladybug or newer), pick an emulator or device, and press **Run**. Or from a terminal:

```bash
./gradlew installDebug
```

Then sign up with any email and a password of 8+ characters and start chatting.

### Tests

```bash
./gradlew test
```

## How the code is organised

```
app/src/main/kotlin/com/maniramesh/aichat/
├── AiChatApp.kt / AppContainer.kt   creates Retrofit, DataStore and repositories (manual DI)
├── MainActivity.kt                  shows login or chat depending on the stored token
├── data/
│   ├── local/TokenStore.kt          DataStore: saves and clears the JWT
│   ├── remote/
│   │   ├── ChatApi.kt               Retrofit interface: one function per endpoint
│   │   ├── Dtos.kt                  JSON request/response classes
│   │   ├── AuthInterceptor.kt       adds "Authorization: Bearer …", logs out on 401
│   │   └── ApiResult.kt             safeApiCall + turning errors into readable messages
│   └── repository/                  AuthRepository, ChatRepository: what the screens call
└── ui/
    ├── auth/                        LoginScreen, RegisterScreen, AuthViewModel
    ├── chat/                        ChatScreen, sidebar, bubbles, input, ChatViewModel
    └── theme/                       colours (light and dark)
```

**MVVM in one sentence:** screens only display `UiState` and call ViewModel functions; ViewModels call repositories; repositories call the API through `safeApiCall`, which always returns `ApiResult.Success` or `ApiResult.Error`, so no screen ever has to catch an exception.

### Following a message from tap to reply

1. `MessageInput` → `ChatViewModel.sendMessage()`
2. The message appears immediately (faded) and the typing indicator shows
3. If there's no conversation yet, `POST /api/conversations` creates one
4. `POST /api/chat/{id}/message` sends the text; `AuthInterceptor` adds the token
5. On success, the faded message is swapped for the saved one plus the AI's reply, and the chat moves to the top of the sidebar
6. On failure, the message is removed, its text goes back into the input, and a snackbar shows the reason

## Changing the backend

All endpoints live in `ChatApi.kt` and all JSON shapes in `Dtos.kt`. If the backend changes a field, those two files are usually the only ones to edit.

## License

MIT
