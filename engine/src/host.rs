//! Pegangan ke host native (Kotlin) yang dipanggil dari JS lewat JNI.

use jni::objects::{GlobalRef, JObject, JValue};
use jni::JavaVM;

/// Host bridge Android (`org.nezha.nugelo.HostBridge`), aman dipakai
/// dari closure JS karena memegang `GlobalRef` + `JavaVM`.
pub struct Host {
    vm: JavaVM,
    bridge: GlobalRef,
}

impl Host {
    pub fn new(vm: JavaVM, bridge: GlobalRef) -> Self {
        Self { vm, bridge }
    }

    /// Panggil method host `method(String)`, mis. `toast`/`setLabel`/`log`.
    pub fn call_string(&self, method: &str, arg: &str) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(jarg) = env.new_string(arg) {
                let _ = env.call_method(
                    &self.bridge,
                    method,
                    "(Ljava/lang/String;)V",
                    &[JValue::Object(&JObject::from(jarg))],
                );
                let _ = env.exception_clear();
            }
        }
    }

    /// Panggil `addButton(String, int)` di host.
    pub fn call_add_button(&self, text: &str, id: i32) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(jtext) = env.new_string(text) {
                let _ = env.call_method(
                    &self.bridge,
                    "addButton",
                    "(Ljava/lang/String;I)V",
                    &[JValue::Object(&JObject::from(jtext)), JValue::Int(id)],
                );
                let _ = env.exception_clear();
            }
        }
    }
}
