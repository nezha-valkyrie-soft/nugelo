//! Handle to the native host (Kotlin) called from JS over JNI.

use jni::objects::{GlobalRef, JObject, JValue};
use jni::JavaVM;

/// Android host bridge (`org.nezha.nugelo.HostBridge`); safe to use
/// from JS closures because it holds a `GlobalRef` + `JavaVM`.
pub struct Host {
    vm: JavaVM,
    bridge: GlobalRef,
}

impl Host {
    pub fn new(vm: JavaVM, bridge: GlobalRef) -> Self {
        Self { vm, bridge }
    }

    /// Call a host `method(String)`, e.g. `toast`/`setLabel`/`log`.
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

    /// Call `addButton(String, int)` on the host.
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
