const apiStatus = document.querySelector("#api-status");
const apiStatusText = document.querySelector("#api-status-text");
const backendState = document.querySelector("#backend-state");
const authForm = document.querySelector("#auth-form");
const authResult = document.querySelector("#auth-result");
const logoutButton = document.querySelector("#logout-button");
const form = document.querySelector("#shorten-form");
const result = document.querySelector("#form-result");
const input = document.querySelector("#url-input");
const linksList = document.querySelector("#links-list");
const refreshLinksButton = document.querySelector("#refresh-links-button");
const analyticsSummary = document.querySelector("#analytics-summary");
const analyticsGrid = document.querySelector("#analytics-grid");

const tokenKey = "url-shortener-token";
const emailKey = "url-shortener-email";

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

authForm.addEventListener("submit", (event) => {
  event.preventDefault();
  const action = event.submitter?.dataset.action || "login";
  authenticate(action);
});

logoutButton.addEventListener("click", () => {
  localStorage.removeItem(tokenKey);
  localStorage.removeItem(emailKey);
  renderAuthState();
  renderLinks([]);
  renderAnalytics(null);
});

refreshLinksButton.addEventListener("click", () => {
  loadMyLinks();
});

async function authenticate(action) {
  const email = document.querySelector("#email-input").value.trim();
  const password = document.querySelector("#password-input").value;
  if (!email || !password) {
    authResult.textContent = "Email and password are required.";
    return;
  }

  authResult.textContent = action === "register" ? "Creating account..." : "Signing in...";

  try {
    if (action === "register") {
      const registerResponse = await fetch("/api/v1/auth/register", {
        method: "POST",
        headers: jsonHeaders(),
        body: JSON.stringify({ email, password }),
      });
      const registerPayload = await registerResponse.json();
      if (!registerResponse.ok) {
        throw new Error(registerPayload.message || "Could not register");
      }
    }

    const loginResponse = await fetch("/api/v1/auth/login", {
      method: "POST",
      headers: jsonHeaders(),
      body: JSON.stringify({ email, password }),
    });
    const loginPayload = await loginResponse.json();
    if (!loginResponse.ok) {
      throw new Error(loginPayload.message || "Could not sign in");
    }

    localStorage.setItem(tokenKey, loginPayload.accessToken);
    localStorage.setItem(emailKey, email.toLowerCase());
    renderAuthState();
    await loadMyLinks();
    renderAnalytics(null);
  } catch (error) {
    authResult.textContent = error.message;
  }
}

async function createShortUrl() {
  const token = localStorage.getItem(tokenKey);
  if (!token) {
    result.textContent = "Sign in before creating a short link.";
    return;
  }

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
        ...jsonHeaders(),
        Authorization: `Bearer ${token}`,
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
    await loadMyLinks();
  } catch (error) {
    result.textContent = error.message;
  }
}

async function loadMyLinks() {
  const token = localStorage.getItem(tokenKey);
  if (!token) {
    renderLinks([]);
    return;
  }

  const response = await fetch("/api/v1/urls/me", {
    headers: {
      Accept: "application/json",
      Authorization: `Bearer ${token}`,
    },
  });

  if (response.status === 401) {
    localStorage.removeItem(tokenKey);
    localStorage.removeItem(emailKey);
    renderAuthState();
    renderLinks([]);
    renderAnalytics(null);
    return;
  }

  const payload = await response.json();
  if (!response.ok) {
    authResult.textContent = payload.message || "Could not load links";
    return;
  }
  renderLinks(payload);
}

function renderLinks(links) {
  linksList.textContent = "";
  if (!links.length) {
    const item = document.createElement("li");
    item.textContent = "No links yet.";
    linksList.append(item);
    return;
  }

  for (const shortUrl of links) {
    const item = document.createElement("li");
    const shortLink = document.createElement("a");
    shortLink.href = shortUrl.shortUrl;
    shortLink.textContent = shortUrl.shortUrl;
    shortLink.target = "_blank";
    shortLink.rel = "noreferrer";

    const destination = document.createElement("span");
    destination.textContent = shortUrl.originalUrl;

    const analyticsButton = document.createElement("button");
    analyticsButton.className = "secondary-button analytics-button";
    analyticsButton.type = "button";
    analyticsButton.textContent = "Analytics";
    analyticsButton.addEventListener("click", () => {
      loadAnalytics(shortUrl.shortCode);
    });

    item.append(shortLink, destination, analyticsButton);
    linksList.append(item);
  }
}

async function loadAnalytics(shortCode) {
  const token = localStorage.getItem(tokenKey);
  if (!token) {
    analyticsSummary.textContent = "Sign in to view analytics.";
    return;
  }

  const response = await fetch(`/api/v1/urls/${shortCode}/analytics`, {
    headers: {
      Accept: "application/json",
      Authorization: `Bearer ${token}`,
    },
  });
  const payload = await response.json();
  if (!response.ok) {
    analyticsSummary.textContent = payload.message || "Could not load analytics";
    return;
  }
  renderAnalytics(payload);
}

function renderAnalytics(analytics) {
  analyticsGrid.textContent = "";
  if (!analytics) {
    analyticsSummary.textContent = "Select an owned link to view analytics.";
    return;
  }

  analyticsSummary.textContent = `${analytics.shortCode} has ${analytics.totalClicks} total clicks.`;
  analyticsGrid.append(
    analyticsGroup("Last 30 Days", analytics.clicksByDay),
    analyticsGroup("Referrers", analytics.topReferrers),
    analyticsGroup("Countries", analytics.countries),
    analyticsGroup("Devices", analytics.devices),
    analyticsGroup("Browsers", analytics.browsers),
  );
}

function analyticsGroup(title, rows) {
  const group = document.createElement("section");
  group.className = "analytics-group";
  const heading = document.createElement("h3");
  heading.textContent = title;
  group.append(heading);

  if (!rows.length) {
    const empty = document.createElement("p");
    empty.textContent = "No data";
    group.append(empty);
    return group;
  }

  for (const row of rows) {
    const line = document.createElement("p");
    const label = document.createElement("span");
    label.textContent = row.label;
    const clicks = document.createElement("strong");
    clicks.textContent = row.clicks;
    line.append(label, clicks);
    group.append(line);
  }
  return group;
}

function renderAuthState() {
  const email = localStorage.getItem(emailKey);
  const signedIn = Boolean(localStorage.getItem(tokenKey));
  logoutButton.hidden = !signedIn;
  authResult.textContent = signedIn ? `Signed in as ${email}` : "Sign in to create short links.";
}

function jsonHeaders() {
  return {
    "Content-Type": "application/json",
    Accept: "application/json",
  };
}

refreshHealth();
renderAuthState();
loadMyLinks();
renderAnalytics(null);
