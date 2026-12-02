import json
import os
from mcp.server import MCPServer

# 1. Initialize MCP server (MCP SDK v2)
mcp = MCPServer("Antigravity Shared Memory Bridge", version="1.0.0")
DB_FILE = os.path.abspath("live_memory.json")

def load_data():
    if not os.path.exists(DB_FILE):
        initial = {
            "project_state": "Initialized",
            "active_tasks": [],
            "shared_decisions": [],
            "chatgpt_notes": [],
            "antigravity_artifacts": []
        }
        with open(DB_FILE, "w") as f:
            json.dump(initial, f, indent=2)
        return initial
    with open(DB_FILE, "r") as f:
        return json.load(f)

def save_data(data):
    with open(DB_FILE, "w") as f:
        json.dump(data, f, indent=2)

@mcp.tool()
def get_synced_state() -> str:
    """Retrieve full project architecture, milestones, and active tasks."""
    return json.dumps(load_data(), indent=2)

@mcp.tool()
def update_shared_memory(category: str, message: str) -> str:
    """
    Append decisions, tasks, or notes to shared memory.
    Valid categories: 'active_tasks', 'shared_decisions', 'chatgpt_notes', 'antigravity_artifacts', 'architecture'
    """
    data = load_data()
    if category in data:
        data[category].append(message)
    else:
        data.setdefault("custom", []).append(f"[{category}] {message}")
    save_data(data)
    return f"Successfully updated category '{category}'."

if __name__ == "__main__":
    # MCP v2 built-in SSE transport runs directly on /sse
    mcp.run(transport="sse", host="0.0.0.0", port=8000)