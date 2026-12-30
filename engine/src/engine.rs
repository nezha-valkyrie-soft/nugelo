//! Single QuickJS runtime (main thread) + callback registry.

use std::cell::RefCell;
use std::sync::Arc;

use rquickjs::{Context, Function, Persistent, Runtime};

use crate::callbacks::CallbackRegistry;
use crate::globals;
use crate::host::Host;

struct Engine {
    // The runtime must outlive the context.
    _runtime: Runtime,
    context: Context,
    callbacks: CallbackRegistry<Persistent<Function<'static>>>,
}

thread_local! {
    static ENGINE: RefCell<Option<Engine>> = const { RefCell::new(None) };
}

/// Create the runtime if needed and install `nugelo`/`console`.
pub fn ensure(host: Arc<Host>) -> Result<(), String> {
    ENGINE.with(|cell| {
        let mut slot = cell.borrow_mut();
        if slot.is_some() {
            return Ok(());
        }
        let runtime = Runtime::new().map_err(|e| e.to_string())?;
        let context = Context::full(&runtime).map_err(|e| e.to_string())?;
        context
            .with(|ctx| globals::install(&ctx, host))
            .map_err(|e| e.to_string())?;
        *slot = Some(Engine {
            _runtime: runtime,
            context,
            callbacks: CallbackRegistry::new(),
        });
        Ok(())
    })
}

/// Run a JS script; return "ok" or an error message.
pub fn eval(script: &str) -> Result<String, String> {
    // Clone the context and drop the borrow: JS closures
    // (nugelo._on) borrow ENGINE again while the script runs.
    let context = ENGINE.with(|cell| cell.borrow().as_ref().map(|e| e.context.clone()));
    let context = context.ok_or("engine not ready")?;
    context.with(|ctx| {
        ctx.eval::<(), _>(script)
            .map(|_| "ok".to_string())
            .map_err(|e| format!("JS error: {e}"))
    })
}

/// Register an event callback; return its id for the host.
pub fn register_callback(cb: Function<'_>) -> Option<i32> {
    let ctx = cb.ctx().clone();
    ENGINE.with(|cell| {
        let mut slot = cell.borrow_mut();
        slot.as_mut()
            .map(|engine| engine.callbacks.register(Persistent::save(&ctx, cb)))
    })
}

/// Native event -> call the JS callback with this id and payload.
pub fn dispatch(id: i32, payload: &str) {
    let found = ENGINE.with(|cell| {
        cell.borrow().as_ref().and_then(|engine| {
            engine
                .callbacks
                .get(id)
                .map(|cb| (engine.context.clone(), cb.clone()))
        })
    });
    if let Some((context, cb)) = found {
        context.with(|ctx| {
            if let Ok(func) = cb.restore(&ctx) {
                let _ = func.call::<_, ()>((payload.to_string(),));
            }
        });
    }
}
