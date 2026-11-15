import type { LeaveStatus } from "../api/types";

/**
 * <status-badge status="APPROVED"></status-badge>
 * Custom element WITHOUT Shadow DOM: it renders into `this`, so the global CSS applies.
 * User/API data is only ever set through textContent (never innerHTML).
 */
class StatusBadge extends HTMLElement {
  static observedAttributes = ["status"];

  connectedCallback() { this.render(); }
  attributeChangedCallback() { this.render(); }

  private render() {
    const status = (this.getAttribute("status") ?? "PENDING") as LeaveStatus;
    const span = document.createElement("span");
    span.className = `badge badge--${status.toLowerCase()}`;
    span.textContent = status;
    this.replaceChildren(span);
  }
}

customElements.define("status-badge", StatusBadge);

// Tells TypeScript that "status-badge" is a known tag, so el("status-badge") and
// document.createElement("status-badge") are typed like built-in tags.
declare global {
  interface HTMLElementTagNameMap {
    "status-badge": StatusBadge;
  }
}
