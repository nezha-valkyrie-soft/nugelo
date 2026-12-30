//! Single QuickJS runtime (main thread) + callback registry.

use std::cell::RefCell;
use std::sync::Arc;

use rquickjs::{Context, Exception, Function, Persistent, Runtime};

use crate::callbacks::CallbackRegistry;
use crate::globals;
use crate::host::Host;

struct Engine {
    runtime: Runtime,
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
            runtime,
            context,
            callbacks: CallbackRegistry::new(),
        });
        Ok(())
    })
}

/// Drain the QuickJS job queue (Promise microtasks).
///
/// QuickJS never runs pending jobs on its own: without this, any
/// `Promise.resolve().then(...)` scheduled during eval (for example
/// RouterOutlet's initial navigation in runtime.js) silently never
/// runs and the app renders an empty root — a blank screen with no
/// error. Drain after every eval and every native callback dispatch,
/// and surface job exceptions instead of swallowing them.
fn drain_jobs(runtime: &Runtime, context: &Context) -> Result<(), String> {
    // Bound the loop so a self-rescheduling microtask cannot hang the UI.
    for _ in 0..10_000 {
        match runtime.execute_pending_job() {
            Ok(true) => {}
            Ok(false) => return Ok(()),
            Err(job_error) => {
                let message = job_error.0.with(|ctx| {
                    let value = ctx.catch();
                    match value.into_object().and_then(Exception::from_object) {
                        Some(exception) => format!("{exception}"),
                        None => "unknown microtask exception".to_string(),
                    }
                });
                return Err(format!("JS error (microtask): {message}"));
            }
        }
    }
    let _ = context;
    Err("JS error: microtask queue did not settle".to_string())
}

fn engine_parts() -> Option<(Runtime, Context)> {
    ENGINE.with(|cell| {
        cell.borrow()
            .as_ref()
            .map(|e| (e.runtime.clone(), e.context.clone()))
    })
}

/// Run a JS script; return "ok" or an error message.
pub fn eval(script: &str) -> Result<String, String> {
    // Clone runtime/context and drop the borrow: JS closures
    // (nugelo._on) borrow ENGINE again while the script runs.
    let (runtime, context) = engine_parts().ok_or("engine not ready")?;
    context.with(|ctx| {
        ctx.eval::<(), _>(script)
            .map_err(|e| format!("JS error: {e}"))
    })?;
    drain_jobs(&runtime, &context)?;
    Ok("ok".to_string())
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
                .map(|cb| (engine.runtime.clone(), engine.context.clone(), cb.clone()))
        })
    });
    if let Some((runtime, context, cb)) = found {
        context.with(|ctx| {
            if let Ok(func) = cb.restore(&ctx) {
                let _ = func.call::<_, ()>((payload.to_string(),));
            }
        });
        let _ = drain_jobs(&runtime, &context);
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn drain_jobs_runs_promise_microtasks() {
        // Regression: v0.4.0 blank screen. RouterOutlet scheduled its
        // initial navigation in a Promise microtask and nothing ever
        // executed pending jobs, so the first page never mounted.
        let runtime = Runtime::new().expect("runtime");
        let context = Context::full(&runtime).expect("context");
        context.with(|ctx| {
            ctx.eval::<(), _>(
                "globalThis.ran = false; Promise.resolve().then(() => { globalThis.ran = true; });",
            )
            .expect("eval");
            let ran: bool = ctx.eval("globalThis.ran").expect("read before drain");
            assert!(!ran, "microtask must not run during eval");
        });
        drain_jobs(&runtime, &context).expect("drain");
        context.with(|ctx| {
            let ran: bool = ctx.eval("globalThis.ran").expect("read after drain");
            assert!(ran, "microtask must run after drain_jobs");
        });
    }

    #[test]
    fn drain_jobs_settles_rejected_promises_without_hanging() {
        // A throw inside .then becomes a rejected promise, not a job
        // exception; runtime.js catches those and shows them on
        // screen. Drain must still settle the queue.
        let runtime = Runtime::new().expect("runtime");
        let context = Context::full(&runtime).expect("context");
        context.with(|ctx| {
            ctx.eval::<(), _>(
                "globalThis.caught = ''; Promise.resolve()\
                 .then(() => { throw new Error('boom'); })\
                 .catch((e) => { globalThis.caught = e.message; });",
            )
            .expect("eval");
        });
        drain_jobs(&runtime, &context).expect("drain");
        context.with(|ctx| {
            let caught: String = ctx.eval("globalThis.caught").expect("read caught");
            assert_eq!(caught, "boom");
        });
    }
}
