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

    /// Call a host `method(String)`, e.g. `toast`/`log`.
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

    /// Call `createView(String, String): int` and return the view id.
    pub fn call_create_view(&self, view_type: &str, props_json: &str) -> i32 {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let (Ok(jtype), Ok(jprops)) = (env.new_string(view_type), env.new_string(props_json))
            {
                let result = env.call_method(
                    &self.bridge,
                    "createView",
                    "(Ljava/lang/String;Ljava/lang/String;)I",
                    &[
                        JValue::Object(&JObject::from(jtype)),
                        JValue::Object(&JObject::from(jprops)),
                    ],
                );
                let _ = env.exception_clear();
                if let Ok(value) = result {
                    return value.i().unwrap_or(0);
                }
            }
        }
        0
    }

    /// Call a host `method(int, int)`, e.g. `addChild`.
    pub fn call_two_ints(&self, method: &str, first: i32, second: i32) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            let _ = env.call_method(
                &self.bridge,
                method,
                "(II)V",
                &[JValue::Int(first), JValue::Int(second)],
            );
            let _ = env.exception_clear();
        }
    }

    /// Call a host `method(int)`, e.g. `setRoot`.
    pub fn call_int(&self, method: &str, arg: i32) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            let _ = env.call_method(&self.bridge, method, "(I)V", &[JValue::Int(arg)]);
            let _ = env.exception_clear();
        }
    }

    /// Call `updateView(int, String)` with fresh props JSON.
    pub fn call_update_view(&self, id: i32, props_json: &str) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(jprops) = env.new_string(props_json) {
                let _ = env.call_method(
                    &self.bridge,
                    "updateView",
                    "(ILjava/lang/String;)V",
                    &[JValue::Int(id), JValue::Object(&JObject::from(jprops))],
                );
                let _ = env.exception_clear();
            }
        }
    }

    /// Call `api(String, String): String` (native API, JSON in/out).
    pub fn call_api(&self, method: &str, args_json: &str) -> String {
        self.call_api_inner("api", method, args_json, None)
    }

    /// Call `apiOn(String, String, int): String` (native API + callback).
    pub fn call_api_on(&self, method: &str, args_json: &str, callback_id: i32) -> String {
        self.call_api_inner("apiOn", method, args_json, Some(callback_id))
    }

    fn call_api_inner(
        &self,
        host_method: &str,
        method: &str,
        args_json: &str,
        callback_id: Option<i32>,
    ) -> String {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let (Ok(jmethod), Ok(jargs)) = (env.new_string(method), env.new_string(args_json)) {
                let method_obj = JObject::from(jmethod);
                let args_obj = JObject::from(jargs);
                let (signature, values): (&str, Vec<JValue>) = match callback_id {
                    Some(id) => (
                        "(Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/String;",
                        vec![
                            JValue::Object(&method_obj),
                            JValue::Object(&args_obj),
                            JValue::Int(id),
                        ],
                    ),
                    None => (
                        "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;",
                        vec![JValue::Object(&method_obj), JValue::Object(&args_obj)],
                    ),
                };
                let result = env.call_method(&self.bridge, host_method, signature, &values);
                let _ = env.exception_clear();
                if let Ok(value) = result {
                    if let Ok(obj) = value.l() {
                        let jstring = jni::objects::JString::from(obj);
                        let text = env.get_string(&jstring).map(|value| {
                            let owned: String = value.into();
                            owned
                        });
                        if let Ok(text) = text {
                            return text;
                        }
                    }
                }
            }
        }
        "{\"ok\":false,\"error\":\"bridge call failed\"}".to_string()
    }

    /// Call `bindEvent(int, String, int)`: view id, event name, callback id.
    pub fn call_bind_event(&self, view_id: i32, event: &str, callback_id: i32) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(jevent) = env.new_string(event) {
                let _ = env.call_method(
                    &self.bridge,
                    "bindEvent",
                    "(ILjava/lang/String;I)V",
                    &[
                        JValue::Int(view_id),
                        JValue::Object(&JObject::from(jevent)),
                        JValue::Int(callback_id),
                    ],
                );
                let _ = env.exception_clear();
            }
        }
    }
}
