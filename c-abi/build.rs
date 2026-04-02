// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

use std::env;
use std::path::PathBuf;

fn main() {
    let crate_dir = env::var("CARGO_MANIFEST_DIR").unwrap();
    let output_dir = PathBuf::from(&crate_dir).join("include");

    std::fs::create_dir_all(&output_dir).unwrap();

    // Generate C header via cbindgen
    match cbindgen::generate(&crate_dir) {
        Ok(bindings) => {
            bindings.write_to_file(output_dir.join("jux.h"));
        }
        Err(e) => {
            eprintln!("Warning: cbindgen failed: {e}. Header not regenerated.");
        }
    }

    // Embed Windows version info resource into jux.dll
    #[cfg(target_os = "windows")]
    {
        let rc_path = PathBuf::from(&crate_dir).join("resource.rc");
        if rc_path.exists() {
            let _ = embed_resource::compile(&rc_path, embed_resource::NONE);
        }
    }
}
