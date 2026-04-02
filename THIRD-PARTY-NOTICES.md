# Third-Party Notices — Jux Toolkit

Jux Toolkit incorporates third-party open-source software. The following
notices are provided in compliance with the license terms of each project.

---

## Rust Dependencies (c-abi/)

### wry

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2020-2024 Tauri Programme within The Commons Conservancy
- **Repository:** https://github.com/tauri-apps/wry

WebView rendering library used by Jux to create and manage native webviews
(WebView2 on Windows, WebKit on macOS, WebKitGTK on Linux).

### tao

- **License:** Apache-2.0
- **Copyright:** Copyright (c) 2020-2024 Tauri Programme within The Commons Conservancy
- **Repository:** https://github.com/tauri-apps/tao

Cross-platform windowing library used by Jux for native window creation,
event loops, and OS integration.

### muda

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2022-2024 Amr Bashir
- **Repository:** https://github.com/amrbashir/muda

Cross-platform menu library used by Jux for native context menus and
menu bars.

### tray-icon

- **License:** MIT / Apache-2.0
- **Copyright:** Copyright (c) 2022-2024 Tauri Programme within The Commons Conservancy
- **Repository:** https://github.com/tauri-apps/tray-icon

Cross-platform system tray library used by Jux for tray icon and
notification area support.

### rfd

- **License:** MIT
- **Copyright:** Copyright (c) 2020 PolyMeilex
- **Repository:** https://github.com/PolyMeilex/rfd

Rusty File Dialogs — cross-platform native file dialog library used by
Jux for open/save file dialogs and message dialogs.

### serde / serde_json

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2014 Erick Tryzelaar, David Tolnay
- **Repository:** https://github.com/serde-rs/serde

Serialization framework used internally for JSON IPC message handling.

### image

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2014 The image-rs Developers
- **Repository:** https://github.com/image-rs/image

Image encoding and decoding library used for window icons, tray icon
support, and screen capture image export (PNG, JPEG, BMP) in jux-robot.

### enigo

- **License:** MIT
- **Copyright:** Copyright (c) 2016 Dustin Bensing
- **Repository:** https://github.com/enigo-rs/enigo

Cross-platform input simulation library used by jux-robot for
programmatic mouse movement, clicking, scrolling, keyboard input,
and text entry.

### xcap

- **License:** Apache-2.0
- **Copyright:** Copyright (c) 2023 nashaofu
- **Repository:** https://github.com/nashaofu/xcap

Cross-platform screen capture library used by jux-robot for full-screen
and region screenshots, pixel color sampling, and monitor enumeration.

### windows-sys / windows

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) Microsoft Corporation
- **Repository:** https://github.com/microsoft/windows-rs

Windows API bindings used for custom titlebar hit testing, DWM integration,
snap layouts, and shell integration on Windows.

### notify-rust

- **License:** MIT / Apache-2.0
- **Copyright:** Copyright (c) 2015 Hendrik Sollich
- **Repository:** https://github.com/hoodie/notify-rust

Desktop notification library used for native OS notifications.

### tauri-winrt-notification

- **License:** MIT / Apache-2.0
- **Copyright:** Copyright (c) 2020-2024 Tauri Programme within The Commons Conservancy
- **Repository:** https://github.com/tauri-apps/winrt-notification

Windows Runtime notification support for Windows toast notifications.

### log / env_logger

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2014 The Rust Project Developers
- **Repository:** https://github.com/rust-lang/log

Logging facade and environment-based logger used for debug output.

### once_cell

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2019 Aleksey Kladov
- **Repository:** https://github.com/matklad/once_cell

Lazy initialization primitives used for global state management.

### dirs-next

- **License:** Apache-2.0 / MIT
- **Copyright:** Copyright (c) 2018-2020 The @xdg-rs members
- **Repository:** https://github.com/xdg-rs/dirs

Platform-specific directory path resolution.

### raw-window-handle

- **License:** Apache-2.0 / MIT / Zlib
- **Copyright:** Copyright (c) 2019 Osspial
- **Repository:** https://github.com/rust-windowing/raw-window-handle

Abstract window handle types for cross-platform window interop.

### cbindgen (build dependency)

- **License:** MPL-2.0
- **Copyright:** Copyright (c) 2017 Mozilla Corporation
- **Repository:** https://github.com/mozilla/cbindgen

C header generator from Rust source. Used at build time only — not
linked into the final binary.

### embed-resource (build dependency)

- **License:** MIT
- **Copyright:** Copyright (c) 2017 nabijaczleweli
- **Repository:** https://github.com/nabijaczleweli/rust-embed-resource

Windows resource embedding. Used at build time only.

---

## Java Dependencies

### JUnit 5 (test only)

- **License:** EPL-2.0
- **Copyright:** Copyright (c) 2015-2024 The JUnit Team
- **Repository:** https://github.com/junit-team/junit5

Unit testing framework. Used in test scope only — not distributed
with the final application.

### Mockito (test only)

- **License:** MIT
- **Copyright:** Copyright (c) 2007 Mockito Contributors
- **Repository:** https://github.com/mockito/mockito

Mocking framework. Used in test scope only — not distributed
with the final application.

---

## License Texts

### Apache License 2.0

Licensed under the Apache License, Version 2.0 (the "License");
you may not use the files except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.

### MIT License

Permission is hereby granted, free of charge, to any person obtaining
a copy of this software and associated documentation files (the
"Software"), to deal in the Software without restriction, including
without limitation the rights to use, copy, modify, merge, publish,
distribute, sublicense, and/or sell copies of the Software, and to
permit persons to whom the Software is furnished to do so, subject
to the following conditions:

The above copyright notice and this permission notice shall be
included in all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT.

### Mozilla Public License 2.0

This Source Code Form is subject to the terms of the Mozilla Public
License, v. 2.0. A copy of the MPL is available at
https://mozilla.org/MPL/2.0/

### Eclipse Public License 2.0

This program and the accompanying materials are made available under
the terms of the Eclipse Public License v. 2.0, available at
https://www.eclipse.org/legal/epl-v20.html
