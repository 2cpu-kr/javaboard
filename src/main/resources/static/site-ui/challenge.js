"use strict";

// The Turnstile check page (templates/challenge.html): Cloudflare's widget calls this once it passes, and the form
// (with the widget's cf-turnstile-response field) goes back to the server.
window.javaboardTurnstilePassed = () => {
    document.querySelector("#challenge-form")?.requestSubmit();
};
