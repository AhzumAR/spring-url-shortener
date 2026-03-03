const apiStatus = document.querySelector("#api-status");
const apiStatusText = document.querySelector("#api-status-text");
const backendState = document.querySelector("#backend-state");
const form = document.querySelector("#shorten-form");
const result = document.querySelector("#form-result");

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
  result.textContent = "Short link creation starts in Phase 3.";
});

refreshHealth();
