//! Permukaan JNI yang dipanggil host Kotlin (`NugeloEngine`).

use std::sync::Arc;

use jni::objects::{JClass, JObject, JString};
use jni::sys::jint;
use jni::JNIEnv;

use crate::engine;
use crate::host::Host;

/// `NugeloEngine.eval(host, script): String` — "ok" atau pesan error JS.
#[no_mangle]
pub extern "system" fn Java_org_nezha_nugelo_NugeloEngine_eval<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    host_obj: JObject<'local>,
    script: JString<'local>,
) -> JString<'local> {
    let result = (|| -> Result<String, String> {
        let script: String = env.get_string(&script).map_err(|e| e.to_string())?.into();
        let vm = env.get_java_vm().map_err(|e| e.to_string())?;
        let bridge = env.new_global_ref(&host_obj).map_err(|e| e.to_string())?;
        engine::ensure(Arc::new(Host::new(vm, bridge)))?;
        engine::eval(&script)
    })();

    let text = result.unwrap_or_else(|e| e);
    env.new_string(text).expect("new_string")
}

/// `NugeloEngine.dispatch(id)` — klik Button native ke callback JS.
#[no_mangle]
pub extern "system" fn Java_org_nezha_nugelo_NugeloEngine_dispatch(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    id: jint,
) {
    engine::dispatch(id);
}
