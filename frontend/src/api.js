let authHeader = "";

export function setCredentials(username, password) {
  authHeader = "Basic " + btoa(`${username}:${password}`);
}

export async function api(path, { method = "GET", body } = {}) {
  const res = await fetch(`/api${path}`, {
    method,
    credentials: "omit", // stops the browser's own login popup
    headers: {
      Authorization: authHeader,
      ...(body && { "Content-Type": "application/json" }),
    },
    body: body && JSON.stringify(body),
  });
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    throw new Error(
      res.status === 401
        ? "Wrong username or password"
        : (data?.message ?? `Request failed (${res.status})`),
    );
  }
  return data;
}

export function tripPeriod(b) {
  const start = b.startTime.slice(0, 5)
  const end = b.endTime.slice(0, 5)
  return `${b.eventDate} ${start} - ${b.endDate ?? b.eventDate} ${end}`
}

export const dateTime = value => new Date(value).toLocaleString('en-MY')

// Dashboards only show trips that fall within the next 7 days, today included
export function inNext7Days(b) {
  const day = offset => new Date(Date.now() + offset * 86400000).toLocaleDateString('en-CA')
  return b.endDate >= day(0) && b.eventDate <= day(6)
}
