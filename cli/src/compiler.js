"use strict";
// Minimal JSX -> h() compiler for Nugelo. Supports elements, string /
// {expression} / boolean attributes, text and {expression} children,
// self-closing tags and fragments. Not a full JS parser: JSX is
// recognised where an expression can start (after =, (, ,, :, [, ?,
// &&, ||, =>, return, { or ;).

const EXPR_START = /(^|[=(:,[?;{]|&&|\|\||=>|\breturn)\s*$/;

function compileJsx(source) {
  let out = "";
  let i = 0;
  while (i < source.length) {
    if (source[i] === "<" && /[A-Za-z>]/.test(source[i + 1] || "") && EXPR_START.test(out)) {
      const parsed = parseElement(source, i);
      out += parsed.code;
      i = parsed.next;
    } else {
      out += source[i];
      i += 1;
    }
  }
  return out;
}

function parseElement(source, start) {
  let i = start + 1;
  if (source[i] === ">") { // fragment <>
    const children = parseChildren(source, i + 1, "");
    return { code: `h(Stack, null${children.code})`, next: children.next };
  }
  const nameMatch = /^[A-Za-z][\w.]*/.exec(source.slice(i));
  const name = nameMatch[0];
  i += name.length;
  const attrs = [];
  for (;;) {
    i = skipSpace(source, i);
    if (source.startsWith("/>", i)) {
      return { code: call(name, attrs, ""), next: i + 2 };
    }
    if (source[i] === ">") {
      const children = parseChildren(source, i + 1, name);
      return { code: call(name, attrs, children.code), next: children.next };
    }
    const attrMatch = /^[A-Za-z_][\w-]*/.exec(source.slice(i));
    if (!attrMatch) throw new Error(`Bad attribute in <${name}> at ${i}`);
    const attr = attrMatch[0];
    i += attr.length;
    i = skipSpace(source, i);
    if (source[i] === "=") {
      i = skipSpace(source, i + 1);
      if (source[i] === '"' || source[i] === "'") {
        const end = source.indexOf(source[i], i + 1);
        attrs.push(`${key(attr)}: ${JSON.stringify(source.slice(i + 1, end))}`);
        i = end + 1;
      } else if (source[i] === "{") {
        const expr = readBraced(source, i);
        attrs.push(`${key(attr)}: ${compileJsx(expr.code)}`);
        i = expr.next;
      } else {
        throw new Error(`Bad attribute value for ${attr} in <${name}>`);
      }
    } else {
      attrs.push(`${key(attr)}: true`);
    }
  }
}

function parseChildren(source, start, name) {
  let i = start;
  const parts = [];
  for (;;) {
    if (i >= source.length) throw new Error(`Unclosed <${name || ""}>`);
    if (source.startsWith("</", i)) {
      const end = source.indexOf(">", i);
      return { code: parts.length ? `, ${parts.join(", ")}` : "", next: end + 1 };
    }
    if (source[i] === "<" && /[A-Za-z>]/.test(source[i + 1] || "")) {
      const child = parseElement(source, i);
      parts.push(child.code);
      i = child.next;
    } else if (source[i] === "{") {
      const expr = readBraced(source, i);
      const code = compileJsx(expr.code).trim();
      if (code) parts.push(code);
      i = expr.next;
    } else {
      let end = i;
      while (end < source.length && source[end] !== "<" && source[end] !== "{") end += 1;
      const text = source.slice(i, end).replace(/\s+/g, " ").trim();
      if (text) parts.push(`Label({ text: ${JSON.stringify(text)} })`);
      i = end;
    }
  }
}

function call(name, attrs, childrenCode) {
  const type = /^[A-Z]/.test(name) ? name : JSON.stringify(name);
  const props = attrs.length ? `{ ${attrs.join(", ")} }` : "null";
  return `h(${type}, ${props}${childrenCode})`;
}

function key(attr) {
  return /^[A-Za-z_$][\w$]*$/.test(attr) ? attr : JSON.stringify(attr);
}

function skipSpace(source, i) {
  while (i < source.length && /\s/.test(source[i])) i += 1;
  return i;
}

// Read a balanced {...} expression, respecting strings and nesting.
function readBraced(source, start) {
  let depth = 0;
  let i = start;
  while (i < source.length) {
    const ch = source[i];
    if (ch === '"' || ch === "'" || ch === "`") {
      i += 1;
      while (i < source.length && source[i] !== ch) {
        if (source[i] === "\\") i += 1;
        i += 1;
      }
    } else if (ch === "{") depth += 1;
    else if (ch === "}") {
      depth -= 1;
      if (depth === 0) return { code: source.slice(start + 1, i), next: i + 1 };
    }
    i += 1;
  }
  throw new Error("Unbalanced { in JSX");
}

module.exports = { compileJsx };
