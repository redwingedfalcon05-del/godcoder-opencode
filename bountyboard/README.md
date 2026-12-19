# BountyBoard

A complete, self-contained Paper bounty plugin using player XP levels as the
bounty currency. It has no external plugin dependencies and runs on both
Paper 1.21.11 (Java 21) and Paper 26.3 (Java 25).

## Features

- Players place bounties on other players with `/bounty place <player> <amount>`.
- Bounties stack on the same target and are capped by `maximum-bounty`.
- Killing a wanted player claims the full bounty in XP levels, removes it, and announces the claim.
- `/bounty list [page]` / `/bounty top [page]` shows a sorted, paginated bounty board.
- `/bounty info <player>` shows one player's active bounty.
- `/bounty remove <player>` (admin) clears a bounty; `/bounty reload` (admin) reloads config and data.
- All bounty state is persisted to `plugins/BountyBoard/data.yml` after every change and on shutdown.
- Tab completion for subcommands, player names, and common amounts.
- Configurable message templates, limits, page size, and broadcasts in `config.yml`.

## Commands and Permissions

| Command | Permission | Description |
| --- | --- | --- |
| `/bounty help` | `bountyboard.use` | Show command help. |
| `/bounty list [page]` | `bountyboard.use` | View active bounties sorted by value. |
| `/bounty place <player> <amount>` | `bountyboard.place` | Place a bounty using your XP levels. |
| `/bounty info <player>` | `bountyboard.use` | Show a player's bounty. |
| `/bounty remove <player>` | `bountyboard.admin` | Remove a bounty. |
| `/bounty reload` | `bountyboard.admin` | Reload config and persisted data. |

`bountyboard.use` and `bountyboard.place` default to `true`; `bountyboard.admin` defaults to `op`.

## Build

```bash
mvn -B test package
```

The jar is written to `target/BountyBoard-*.jar`. Drop it in `plugins/` on a Paper 1.21.11+ server.
