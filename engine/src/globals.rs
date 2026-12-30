//! JS globals provided by the engine: `nugelo` and `console`.
//!
//! The low-level bridge (`nugelo._create/_addChild/_setRoot/_update/_on`)
//! is used by the JS runtime (`runtime.js`), which defines the public
//! components: Page, Stack, Grid, Scroll, Absolute, SafeArea, Label,
//! Button, TextField, Switch, Image, Card, Divider, Progress, Spinner,
//! Toast and `render()`.

use std::sync::Arc;

use rquickjs::{Ctx, Function, Object, Result};

use crate::engine::register_callback;
use crate::host::Host;

/// JS component runtime, evaluated after the bridge is installed.
const RUNTIME_JS: &str = include_str!("runtime.js");

/// Install the `nugelo` bridge, `console.log`, and the component runtime.
pub fn install(ctx: &Ctx<'_>, host: Arc<Host>) -> Result<()> {
    let nugelo = Object::new(ctx.clone())?;

    let h = host.clone();
    nugelo.set(
        "toast",
        Function::new(ctx.clone(), move |msg: String| h.call_string("toast", &msg))?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_create",
        Function::new(ctx.clone(), move |view_type: String, props: String| {
            h.call_create_view(&view_type, &props)
        })?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_addChild",
        Function::new(ctx.clone(), move |parent: i32, child: i32| {
            h.call_two_ints("addChild", parent, child)
        })?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_setRoot",
        Function::new(ctx.clone(), move |id: i32| h.call_int("setRoot", id))?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_update",
        Function::new(ctx.clone(), move |id: i32, props: String| {
            h.call_update_view(id, &props)
        })?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_on",
        Function::new(
            ctx.clone(),
            move |view_id: i32, event: String, cb: Function<'_>| {
                if let Some(callback_id) = register_callback(cb) {
                    h.call_bind_event(view_id, &event, callback_id);
                }
            },
        )?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_api",
        Function::new(ctx.clone(), move |method: String, args: String| {
            h.call_api(&method, &args)
        })?,
    )?;

    let h = host.clone();
    nugelo.set(
        "_apiOn",
        Function::new(
            ctx.clone(),
            move |method: String, args: String, cb: Function<'_>| match register_callback(cb) {
                Some(id) => h.call_api_on(&method, &args, id),
                None => "{\"ok\":false}".to_string(),
            },
        )?,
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

    ctx.eval::<(), _>(RUNTIME_JS)?;
    Ok(())
}
