export interface ElOptions {
  /** Space-separated classes, e.g. "btn btn--primary". */
  className?: string;
  /** Visible text. Set with textContent, so it is always safe for API/user data. */
  text?: string;
  /** Other attributes, e.g. { type: "email", required: "" }. Values are stored as plain text. */
  attrs?: Record<string, string>;
}

/**
 * Creates an element in one line, without innerHTML.
 *
 *   const button = el("button", { className: "btn", text: "Annuler", attrs: { type: "button" } });
 *
 * The return type follows the tag ("button" -> HTMLButtonElement), so you can keep
 * setting typed properties afterwards (button.autofocus = true).
 *
 * SECURITY RULE: never pass `href` or `src` built from API/user data (a "javascript:" URL
 * runs code). Event handlers are added with addEventListener, never as "on..." attributes:
 * those are refused below.
 */
export function el<K extends keyof HTMLElementTagNameMap>(
  tag: K,
  options: ElOptions = {},
): HTMLElementTagNameMap[K] {
  const node = document.createElement(tag);
  if (options.className !== undefined) node.className = options.className;
  if (options.text !== undefined) node.textContent = options.text;

  for (const [name, value] of Object.entries(options.attrs ?? {})) {
    // "onclick" etc. would turn a string into running code: use addEventListener instead.
    if (name.toLowerCase().startsWith("on")) {
      throw new Error(`el(): use addEventListener instead of the "${name}" attribute`);
    }
    node.setAttribute(name, value);
  }
  return node;
}
