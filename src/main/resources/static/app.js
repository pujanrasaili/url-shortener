"use strict";

const form = document.getElementById("shorten-form");
const longUrl = document.getElementById("long-url");
const shortUrl = document.getElementById("short-url");
const submitButton = document.getElementById("submit-button");
const copyButton = document.getElementById("copy-button");
const openLink = document.getElementById("open-link");
const result = document.getElementById("result");
const statusText = document.getElementById("status");

let busy = false;

function showStatus(message, isError = false) {
    statusText.textContent = message;
    statusText.classList.toggle("error", isError);
}

form.addEventListener("submit", async (event) => {
    event.preventDefault();

    if (busy) {
        return;
    }

    busy = true;
    submitButton.disabled = true;
    longUrl.readOnly = true;
    submitButton.textContent = "Shortening...";
    result.hidden = true;

    shortUrl.value = "";
    openLink.removeAttribute("href");

    showStatus("");

    try {
        const response = await fetch("/api/shorten", {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify({
                longUrl: longUrl.value.trim()
            })
        });

        const data = await response.json().catch(() => null);

        if (!response.ok) {
            const details = Array.isArray(data?.details)
                ? data.details.filter(item => typeof item === "string")
                : [];

            throw new Error(
                details.join(" ") ||
                data?.message ||
                "Unable to shorten this URL."
            );
        }

        if (typeof data?.shortUrl !== "string") {
            throw new Error("The server returned an invalid response.");
        }

        const parsedUrl = new URL(data.shortUrl);

        if (!["http:", "https:"].includes(parsedUrl.protocol)) {
            throw new Error("The server returned an unsupported URL.");
        }

        shortUrl.value = parsedUrl.href;
        openLink.href = parsedUrl.href;
        result.hidden = false;

        showStatus("Short URL created successfully.");

    } catch (error) {
        showStatus(error.message || "Request failed.", true);

    } finally {
        busy = false;
        submitButton.disabled = false;
        longUrl.readOnly = false;
        submitButton.textContent = "Shorten URL";
    }
});

copyButton.addEventListener("click", async () => {
    if (!shortUrl.value) {
        return;
    }

    try {
        if (!navigator.clipboard) {
            throw new Error("Clipboard unavailable.");
        }

        await navigator.clipboard.writeText(shortUrl.value);

        showStatus("Short URL copied.");

    } catch {
        shortUrl.focus();
        shortUrl.select();
        showStatus("Press Ctrl+C or use your device's copy command.");
    }
});
