"""Normalize AppIcon sizes and list icon containers to the reference miniapp."""
from pathlib import Path
import re

ROOT = Path(r"d:\Rebuild4PR\miniprogram\src")

# Reference project uses rpx directly:
# utility 24-28, field 32, list 36, nav 40, quick 52, empty 80.
SIZE_MAP = {
    12: 24,
    14: 28,
    16: 32,
    18: 32,
    20: 36,
    22: 40,
    24: 44,
    26: 48,
    28: 52,
    30: 56,
    34: 52,
    44: 68,
    48: 80,
    64: 96,
    72: 112,
}


def normalize_sizes(text: str) -> str:
    """Convert legacy pseudo-px size values to explicit rpx design sizes."""

    def replace(match: re.Match[str]) -> str:
        old = int(match.group(1))
        return f':size="{SIZE_MAP.get(old, old)}"'

    return re.sub(r':size="(\d+)"', replace, text)


def normalize_list_icons(text: str) -> str:
    """Use one iOS fill/color for all list-leading icons."""
    # Remove status-dependent yellow/green/white fills.
    text = re.sub(
        r'<view class="li-ico"\s+:style="\{\s*background:\s*[^}]+\}">',
        '<view class="li-ico">',
        text,
    )
    text = re.sub(
        r'<view class="li-ico"\s+:style="\{\s*backgroundColor:\s*[^}]+\}">',
        '<view class="li-ico">',
        text,
    )

    # The next AppIcon inside li-ico uses the common foreground token.
    text = re.sub(
        r'(<view class="li-ico">\s*\n\s*<AppIcon\b[^>]*?)color="#2563EB"',
        r'\1color="#1C1C1E"',
        text,
    )

    # Ensure every li-ico receives one shared light-gray fill.
    text = re.sub(
        r'(\.li-ico\s*\{\s*\n)(?!\s*background:)',
        r'\1  background: #F2F2F7;\n  border: 1rpx solid #E5E5EA;\n',
        text,
    )
    return text


def normalize_message_icons(text: str, path: Path) -> str:
    """Match the reference message-list icon treatment."""
    if path.as_posix().endswith("pages/message/index.vue"):
        text = re.sub(
            r'<view class="message-icon"\s+:style="\{[^}]+\}">',
            '<view class="message-icon">',
            text,
        )
        text = re.sub(
            r'(<view class="message-icon">\s*\n\s*<AppIcon\b[^>]*?):color="[^"]+"',
            r'\1color="#1C1C1E"',
            text,
        )
        text = re.sub(
            r'(\.message-icon\s*\{\s*\n)(?!\s*background:)',
            r'\1  background: #F2F2F7;\n  border: 1rpx solid #E5E5EA;\n',
            text,
        )
    return text


changed = []
for path in ROOT.rglob("*.vue"):
    original = path.read_text(encoding="utf-8")
    updated = normalize_sizes(original)
    updated = normalize_list_icons(updated)
    updated = normalize_message_icons(updated, path)
    if updated != original:
        path.write_text(updated, encoding="utf-8", newline="\n")
        changed.append(str(path.relative_to(ROOT)))

print(f"normalized {len(changed)} files")
for item in changed:
    print(item)
