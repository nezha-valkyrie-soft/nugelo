//! Nugelo engine spike (langkah 1): QuickJS runtime + bridge ke host native.
//!
//! JS yang jalan di QuickJS bisa memanggil host Android (Kotlin) lewat
//! objek global `nugelo`:
//!
//! ```js
//! nugelo.label("Halo dari JS")          // TextView native
//! nugelo.button("Klik", () => { ... })  // Button native + callback JS
//! nugelo.toast("Halo")                  // android.widget.Toast native
//! console.log("...")                    // Logcat
//! ```
//!
//! Semua panggilan itu menyeberang JNI ke `org.nezha.nugelo.HostBridge`
//! di sisi Kotlin, yang membuat view native asli. Bukan WebView.
//!
//! Batasan spike: satu runtime, hanya thread utama (UI thread), belum ada
//! JSX/state/router — itu langkah berikutnya di roadmap.

use std::cell::RefCell;
use std::collections::HashMap;
use std::sync::Arc;

use jni::objects::{GlobalRef, JClass, JObject, JString, JValue};
use jni::sys::jint;
use jni::{JNIEnv, JavaVM};
use rquickjs::{Context, Function, Object, Persistent, Runtime};

/// Pegangan ke host Kotlin, aman dipakai dari closure JS.
struct Host {
    vm: JavaVM,
    bridge: GlobalRef,
}

impl Host {
    fn call_string(&self, method: &str, arg: &str) {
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

    fn call_add_button(&self, text: &str, id: i32) {
        if let Ok(mut env) = self.vm.attach_current_thread() {
            if let Ok(jtext) = env.new_string(text) {
                let _ = env.call_method(
                    &self.bridge,
                    "addButton",
                    "(Ljava/lang/String;I)V",
                    &[
                        JValue::Object(&JObject::from(jtext)),
                        JValue::Int(id),
                    ],
                );
                let _ = env.exception_clear();
            }
        }
    }
}

struct Engine {
    // Runtime harus hidup selama Context dipakai.
    _runtime: Runtime,
    context: Context,
    callbacks: HashMap<i32, Persistent<Function<'static>>>,
    next_id: i32,
}

thread_local! {
    static ENGINE: RefCell<Option<Engine>> = const { RefCell::new(None) };
}

/// Pasang objek global `nugelo` + `console` ke konteks JS.
fn install_globals(ctx: &rquickjs::Ctx<'_>, host: Arc<Host>) -> rquickjs::Result<()> {
    let nugelo = Object::new(ctx.clone())?;

    let h = host.clone();
    nugelo.set(
        "toast",
        Function::new(ctx.clone(), move |msg: String| h.call_string("toast", &msg))?,
    )?;

    let h = host.clone();
    nugelo.set(
        "label",
        Function::new(ctx.clone(), move |text: String| {
            h.call_string("setLabel", &text)
        })?,
    )?;

    let h = host.clone();
    nugelo.set(
        "button",
        Function::new(ctx.clone(), move |text: String, cb: Function<'_>| {
            let id = ENGINE.with(|cell| {
                let mut slot = cell.borrow_mut();
                match slot.as_mut() {
                    Some(engine) => {
                        let id = engine.next_id;
                        engine.next_id += 1;
                        engine
                            .callbacks
                            .insert(id, Persistent::save(cb.ctx(), &cb));
                        id
                    }
                    None => -1,
                }
            });
            if id >= 0 {
                h.call_add_button(&text, id);
            }
        })?,
    )?;

    ctx.globals().set("nugelo", nugelo)?;

    let console = Object::new(ctx.clone())?;
    let h = host;
    console.set(
        "log",
        Function::new(ctx.clone(), move |msg: String| h.call_string("log", &msg))?,
    )?;
    ctx.globals().set("console", console)?;

    Ok(())
}

fn ensure_engine(host: Arc<Host>) -> Result<(), String> {
    ENGINE.with(|cell| {
        let mut slot = cell.borrow_mut();
        if slot.is_some() {
            return Ok(());
        }
        let runtime = Runtime::new().map_err(|e| e.to_string())?;
        let context = Context::full(&runtime).map_err(|e| e.to_string())?;
        context
            .with(|ctx| install_globals(&ctx, host))
            .map_err(|e| e.to_string())?;
        *slot = Some(Engine {
            _runtime: runtime,
            context,
            callbacks: HashMap::new(),
            next_id: 1,
        });
        Ok(())
    })
}

/// JNI: `NugeloEngine.eval(host, script): String`
/// Mengembalikan "ok" atau pesan error JS.
#[no_mangle]
pub extern "system" fn Java_org_nezha_nugelo_NugeloEngine_eval<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    host_obj: JObject<'local>,
    script: JString<'local>,
) -> JString<'local> {
    let result = (|| -> Result<String, String> {
        let script: String = env
            .get_string(&script)
            .map_err(|e| e.to_string())?
            .into();
        let vm = env.get_java_vm().map_err(|e| e.to_string())?;
        let bridge = env
            .new_global_ref(&host_obj)
            .map_err(|e| e.to_string())?;
        ensure_engine(Arc::new(Host { vm, bridge }))?;

        // Clone context lalu lepas borrow: closure JS (nugelo.button)
        // meminjam ENGINE lagi saat script jalan.
        let context = ENGINE.with(|cell| {
            cell.borrow()
                .as_ref()
                .map(|engine| engine.context.clone())
        });
        let context = context.ok_or("engine belum siap")?;
        context.with(|ctx| {
            ctx.eval::<(), _>(script.as_str())
                .map(|_| "ok".to_string())
                .map_err(|e| format!("JS error: {e}"))
        })
    })();

    let text = result.unwrap_or_else(|e| e);
    env.new_string(text).expect("new_string")
}

/// JNI: `NugeloEngine.dispatch(id)` — klik Button native memanggil
/// callback JS yang didaftarkan lewat `nugelo.button(...)`.
#[no_mangle]
pub extern "system" fn Java_org_nezha_nugelo_NugeloEngine_dispatch(
    _env: JNIEnv<'_>,
    _class: JClass<'_>,
    id: jint,
) {
    let found = ENGINE.with(|cell| {
        cell.borrow().as_ref().and_then(|engine| {
            engine
                .callbacks
                .get(&id)
                .map(|cb| (engine.context.clone(), cb.clone()))
        })
    });
    if let Some((context, cb)) = found {
        context.with(|ctx| {
            if let Ok(func) = cb.restore(&ctx) {
                let _ = func.call::<_, ()>(());
            }
        });
    }
}
