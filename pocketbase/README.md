# PocketBase backend (Fedora + Tailscale)

This app syncs to [PocketBase](https://pocketbase.io/) on your Fedora server. PocketBase is a single binary with built-in SQLite, REST API, and user auth — ideal for personal use and a few friends.

## Install on Fedora

```bash
# Download latest PocketBase for linux_amd64 from https://pocketbase.io/docs/
wget https://github.com/pocketbase/pocketbase/releases/download/v0.25.8/pocketbase_0.25.8_linux_amd64.zip
unzip pocketbase_*_linux_amd64.zip -d /opt/pocketbase
sudo useradd -r -s /sbin/nologin pocketbase || true
sudo chown -R pocketbase:pocketbase /opt/pocketbase
```

## Run (bind to Tailscale interface or all interfaces)

```bash
# Example: listen on all interfaces; restrict with firewall to tailscale0 only
/opt/pocketbase/pocketbase serve --http=0.0.0.0:8090
```

Use your machine’s **Tailscale IP** (e.g. `http://100.x.x.x:8090`) in the Android app **Settings → Server URL**.

## First-time admin setup

1. Open `http://<tailscale-ip>:8090/_/` in a browser.
2. Create the admin account.
3. Create collections (or import schema):

### Collections

**expenses** (base collection)

| Field       | Type   | Notes        |
|------------|--------|--------------|
| row_number | Number | Display row# |
| date       | Date   |              |
| doc_number | Text   |              |
| vendor     | Text   |              |
| tag        | Text   | e.g. car     |
| zero_vat   | Number | ex VAT       |
| vat        | Number |              |
| with_vat   | Number | inc VAT      |
| attachment | File   | optional     |

**saved_tags** (base collection)

| Field | Type | Notes              |
|-------|------|--------------------|
| name  | Text | unique tag labels  |

### API rules (authenticated users only)

For both collections, set **List / View / Create / Update / Delete** rules to:

```
@request.auth.id != ''
```

### App users

In the admin UI: **Settings → Users** → create accounts for yourself and friends. They log in from the Android app with email + password.

## systemd service (optional)

```ini
[Unit]
Description=PocketBase
After=network.target

[Service]
User=pocketbase
ExecStart=/opt/pocketbase/pocketbase serve --http=0.0.0.0:8090
WorkingDirectory=/opt/pocketbase
Restart=on-failure

[Install]
WantedBy=multi-user.target
```

## Alternatives

- **Supabase**: Replace `PocketBaseApi` with Supabase REST/PostgREST; schema maps 1:1.
- **Plain SQLite on server**: Use PocketBase anyway (it *is* SQLite) or expose a small custom API.

The Android app works **offline-first** (Room). Sync runs after login when Tailscale is reachable.
