const apiStatus = document.querySelector("#api-status");
const apiStatusText = document.querySelector("#api-status-text");
const backendState = document.querySelector("#backend-state");
const form = document.querySelector("#shorten-form");
const result = document.querySelector("#form-result");
const input = document.querySelector("#url-input");

async function refreshHealth() {
  try {
    const response = await fetch("/api/v1/health", {
      headers: {
        Accept: "application/json",
      },
    });

    if (!response.ok) {
      throw new Error(`Health check failed with ${response.status}`);
    }

    const payload = await response.json();
    apiStatus.dataset.state = "online";
    apiStatusText.textContent = "API online";
    backendState.textContent = payload.status.toUpperCase();
    result.textContent = "Backend is ready for Phase 1 checks.";
  } catch (error) {
    apiStatus.dataset.state = "offline";
    apiStatusText.textContent = "API offline";
    backendState.textContent = "Offline";
    result.textContent = error.message;
  }
}

form.addEventListener("submit", (event) => {
  event.preventDefault();
  createShortUrl();
});

async function createShortUrl() {
  const originalUrl = input.value.trim();
  if (!originalUrl) {
    result.textContent = "Enter a destination URL first.";
    input.focus();
    return;
  }

  result.textContent = "Creating short link...";

  try {
    const response = await fetch("/api/v1/urls", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Accept: "application/json",
      },
      body: JSON.stringify({ originalUrl }),
    });

    const payload = await response.json();
    if (!response.ok) {
      throw new Error(payload.message || "Could not create short link");
    }

    result.textContent = "";
    const label = document.createElement("span");
    label.textContent = "Short link: ";
    const link = document.createElement("a");
    link.href = payload.shortUrl;
    link.textContent = payload.shortUrl;
    link.target = "_blank";
    link.rel = "noreferrer";
    result.append(label, link);
  } catch (error) {
    result.textContent = error.message;
  }
}

refreshHealth();
