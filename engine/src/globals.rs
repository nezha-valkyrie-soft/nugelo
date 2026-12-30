//! Objek global JS yang disediakan engine: `nugelo` dan `console`.

use std::sync::Arc;

use rquickjs::{Ctx, Function, Object, Result};

use crate::engine::register_button_callback;
use crate::host::Host;

/// Pasang `nugelo.{toast,label,button}` dan `console.log` ke konteks JS.
pub fn install(ctx: &Ctx<'_>, host: Arc<Host>) -> Result<()> {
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
            if let Some(id) = register_button_callback(cb) {
                h.call_add_button(&text, id);
            }
        })?,
    )?;

    ctx.globals().set("nugelo", nugelo)?;

    let console = Object::new(ctx.clone())?;
    console.set(
        "log",
        Function::new(ctx.clone(), move |msg: String| {
            host.call_string("log", &msg)
        })?,
    )?;
    ctx.globals().set("console", console)?;

    Ok(())
}
