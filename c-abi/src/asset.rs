// Copyright (c) 2026 XTREME SOFTWARE SOLUTIONS
//
// This file is part of Jux Toolkit.
//
// Jux Toolkit is dual-licensed:
//   - AGPL-3.0 for open-source use (see LICENSE)
//   - Commercial license for proprietary use (see LICENSE-COMMERCIAL.md)
//
// Unless you have a commercial license, you must comply with the AGPL-3.0.

//! Asset serving via a C callback resolver.
//!
//! The host registers a resolver function that maps URI strings to asset data.
//! When the webview's custom protocol handler receives a request, it calls
//! the resolver to obtain the asset bytes and MIME type.

use std::ffi::{c_void, CStr};
use std::sync::Mutex;

use crate::{ffi_try, JuxAsset, JuxAssetResolverFn, JuxResult};

/// Stored asset resolver callback and context.
#[allow(dead_code)]
struct AssetResolverEntry {
    resolver: JuxAssetResolverFn,
    ctx: *mut c_void,
}
unsafe impl Send for AssetResolverEntry {}
unsafe impl Sync for AssetResolverEntry {}

/// Global asset resolver. Set once during app initialization.
static ASSET_RESOLVER: Mutex<Option<AssetResolverEntry>> = Mutex::new(None);

/// Register the asset resolver callback for custom protocol handling.
///
/// The resolver is called with a URI string and the context pointer whenever
/// the webview requests a resource via the `jux://` protocol. It must return
/// a `JuxAsset` struct with data pointer, length, and MIME type. If the asset
/// is not found, return a `JuxAsset` with `data` set to null.
///
/// - `_app`: application handle (reserved for future per-app resolvers).
/// - `resolver`: the C callback function.
/// - `ctx`: opaque context pointer passed to the resolver on each call.
#[no_mangle]
pub unsafe extern "C" fn jux_asset_set_resolver(
    _app: *mut c_void,
    resolver: JuxAssetResolverFn,
    ctx: *mut c_void,
) -> JuxResult {
    ffi_try!({
        let mut guard = ASSET_RESOLVER.lock().unwrap();
        *guard = Some(AssetResolverEntry { resolver, ctx });
        Ok(())
    })
}

/// Resolve an asset URI using the registered resolver callback.
///
/// Returns `Some((data_vec, mime_string))` if the resolver returned non-null data,
/// or `None` if no resolver is registered or the asset was not found.
///
/// This is called internally by the webview custom protocol handler.
#[allow(dead_code)]
pub(crate) unsafe fn resolve_asset(uri: &str) -> Option<(Vec<u8>, String)> {
    let guard = ASSET_RESOLVER.lock().unwrap();
    let entry = guard.as_ref()?;

    let c_uri = match std::ffi::CString::new(uri) {
        Ok(cs) => cs,
        Err(_) => return None,
    };

    let asset: JuxAsset = (entry.resolver)(c_uri.as_ptr(), entry.ctx);

    if asset.data.is_null() || asset.len == 0 {
        return None;
    }

    let data = std::slice::from_raw_parts(asset.data, asset.len).to_vec();

    let mime = if asset.mime_type.is_null() {
        "application/octet-stream".to_string()
    } else {
        CStr::from_ptr(asset.mime_type)
            .to_str()
            .unwrap_or("application/octet-stream")
            .to_string()
    };

    Some((data, mime))
}
