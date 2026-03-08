# WritingPrompts App Design

## Overview

Minimal writing application that fetches prompts from Reddit r/writingprompts and presents them with a distraction-free editor. Black background, white monospace text, cursor. Works on Android, Windows, and Linux via Kotlin Multiplatform.

## Tech Stack

- **UI**: Compose Multiplatform (single codebase for Android + Desktop)
- **Database**: SQLDelight (cross-platform SQLite)
- **Networking**: Ktor client (Reddit JSON API, no auth required)
- **Language**: Kotlin Multiplatform

## Architecture

```
Compose Multiplatform UI
├── PromptRepo (fetch, cache, prune prompts)
├── StoryRepo (stories, auto-save, completion)
├── RedditSync (Ktor, background periodic fetch)
├── AutoSave (debounced 500ms writes)
└── SQLDelight Database (prompts, stories, app_state)
```

## Data Model

### prompts
| Column | Type | Notes |
|--------|------|-------|
| id | TEXT PK | Reddit post ID |
| title | TEXT | The prompt text |
| author | TEXT | Reddit author |
| reddit_url | TEXT | Link to original post |
| score | INTEGER | Reddit karma/upvotes |
| fetched_at | INTEGER | Unix timestamp |
| is_completed | INTEGER | 0 = active, 1 = completed |

### stories
| Column | Type | Notes |
|--------|------|-------|
| id | INTEGER PK | Auto-increment |
| prompt_id | TEXT FK | References prompts(id) |
| content | TEXT | Story text, default empty |
| created_at | INTEGER | Unix timestamp |
| updated_at | INTEGER | Updated on every auto-save |

### app_state
| Column | Type | Notes |
|--------|------|-------|
| id | INTEGER PK | Always 1 (single row) |
| last_prompt_id | TEXT FK | Last viewed prompt |
| last_sync_at | INTEGER | Last Reddit sync time |

## Prompt Management

- Fetch from `r/writingprompts.json` (public endpoint, no auth)
- Background periodic sync, cached locally
- Prompts sorted by score DESC in browse order
- Unwritten prompts older than 30 days pruned during sync
- Prompts with stories are never pruned

## UI Design

```
┌──────────────────────────────────────┐
│ [checkmark]                       ?  │
│                                      │
│  [WP] You discover that your cat     │
│  has been writing a memoir about     │
│  living with you...                  │
│                                      │
│  ─────────────────────────────────   │
│                                      │
│  The first chapter was titled        │
│  "The Food Giver." I found it       │
│  wedged between the couch cushions|  │
│                                      │
└──────────────────────────────────────┘
```

- Black background, white monospace text
- Prompt at top, thin separator, story editor below
- Blinking cursor at typing position
- Two subtle icons (30% opacity white), always visible on all platforms:
  - Top-left: checkmark icon — toggles between main rotation and completed section
  - Top-right: `?` icon — opens help dialog listing keyboard shortcuts

## Navigation

- **Desktop**: Ctrl+Left / Ctrl+Right to switch prompts
- **Mobile**: Swipe left/right to switch prompts
- **Desktop**: Ctrl+Shift+Left / Ctrl+Shift+Right to browse completed section
- **Ctrl+D**: Mark current prompt as completed
- Prompt transitions: simple fade or instant swap

## Help Dialog

Triggered by `?` icon (or keyboard shortcut). Minimal overlay listing available shortcuts. Dismissed by tapping anywhere or pressing Escape.

## Auto-Save

- Debounced at 500ms after last keystroke
- Writes story content + updated_at to SQLite
- No manual save needed

## App Launch Behavior

- Opens to last viewed prompt (from app_state)
- Shows existing story text if any, cursor at end
- Triggers background sync if enough time has passed since last sync
