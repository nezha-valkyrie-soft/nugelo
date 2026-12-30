//! Runtime QuickJS tunggal (thread utama) + registry callback.

use std::cell::RefCell;
use std::sync::Arc;

use rquickjs::{Context, Function, Persistent, Runtime};

use crate::callbacks::CallbackRegistry;
use crate::globals;
use crate::host::Host;

struct Engine {
    // Runtime harus hidup selama Context dipakai.
    _runtime: Runtime,
    context: Context,
    callbacks: CallbackRegistry<Persistent<Function<'static>>>,
}

thread_local! {
    static ENGINE: RefCell<Option<Engine>> = const { RefCell::new(None) };
}

/// Buat runtime bila belum ada, lalu pasang global `nugelo`/`console`.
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

/// Jalankan script JS; kembalikan "ok" atau pesan error.
pub fn eval(script: &str) -> Result<String, String> {
    // Clone context lalu lepas borrow: closure JS (nugelo.button)
    // meminjam ENGINE lagi saat script jalan.
    let context = ENGINE.with(|cell| cell.borrow().as_ref().map(|e| e.context.clone()));
    let context = context.ok_or("engine belum siap")?;
    context.with(|ctx| {
        ctx.eval::<(), _>(script)
            .map(|_| "ok".to_string())
            .map_err(|e| format!("JS error: {e}"))
    })
}

/// Daftarkan callback klik Button; kembalikan id untuk host native.
pub fn register_button_callback(cb: Function<'_>) -> Option<i32> {
    let ctx = cb.ctx().clone();
    ENGINE.with(|cell| {
        let mut slot = cell.borrow_mut();
        slot.as_mut()
            .map(|engine| engine.callbacks.register(Persistent::save(&ctx, cb)))
    })
}

/// Klik Button native -> panggil callback JS dengan id ini.
pub fn dispatch(id: i32) {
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
                let _ = func.call::<_, ()>(());
            }
        });
    }
}
