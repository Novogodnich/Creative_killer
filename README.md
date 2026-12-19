# Creative Killer

**Creative Killer** is a **server-side** mod for Minecraft 1.21.11 ([Security updates only](https://github.com/Novogodnich/Creative_killer/issues/2)) and 26.3.

It adds an administration tool. The tool allows server operators and authorized players to instantly eliminate troublemakers or test game mechanics while bypassing Creative Mode, immortality effects, and third-party modifications.

Since this is a server mod, **players don't need to download anything**.

## Features

* **Full Creative Mode Bypass:** Standard Minecraft damage ignores players in Creative. This mod bypasses this limitation at the server level.
* **Ignoring Immortality Mods:** Instead of dealing standard damage, the code uses a hard entity removal method (`discard()`), bypassing normal damage mechanics such as Totems of Undying, custom armor, and many third-party invulnerability effects.
* **Safety for Regular Players:** By default, the elimination weapon works **strictly in the hands of server operators (OP)**. A regular player, even if they somehow obtain this item, cannot activate its property without the required permissions.
* **Permission API Support:** Server administrators can grant specific permissions to regular players, allowing them to use Creative Killer without making them operators.
* **Vanilla Compatibility:** The mod does not register new items in the game registry, which eliminates client crashes caused by missing custom item registrations. The logic is tied to a regular Netherite Sword with a specific name component.
* **Configurable "Kill With Any Item" Mode:** An optional server-side mode lets operators (or players with the special permission) kill entities with **any item**, without needing the Creative Killer sword.
* **Configurable OP Bypass:** Server operators can be forced to rely on permissions instead of their OP status — useful for testing permission setups or for servers where OP is granted broadly.

---

## Installation and Usage

You can just download it, but if you want hardcore...

1. Compile the project using the command `./gradlew clean build`.
2. Place the resulting `.jar` file from the `build/libs/` folder into your server's `mods` folder.
3. Restart the server.

# ### How to Obtain the Weapon

Creative Killer now has its own command for obtaining the weapon!

Simply run:

```text
/ck
```

The command gives you a Creative Killer sword directly into your inventory

The command requires the `creative-killer.getCK` permission. Server operators can use it by default, unless `GET_CK` is included in `permissions_for_ops_needed_categories`.
### "Kill With Any Item" Mode

If `active_all_mode` is enabled in the config, any item held by a permitted player becomes a Creative Killer. No special sword is required — a regular hit with anything (a stick, a block, a fist) will instantly eliminate the target.

---
## Configuration

The config file is located at `config/creative_killer.json` and is created automatically on first launch. If the file is missing or invalid, defaults are used.

| Option | Default | Description |
|---|---|---|
| `active_all_mode` | `false` | When `true`, **any item** held by a permitted player acts as a Creative Killer. When `false`, only the Netherite Sword named `Creative Killer` works. |
| `permissions_for_ops_needed_categories` | `[KILL_ANY_ITEM]` | A list of operation categories for which OP status does not bypass permission checks. Available values: `KILL_ALL`, `KILL_MOB`, `KILL_PLAYER`, `GET_CK`, `KILL_ANY_ITEM`. |

### Example config

```json
{
  "active_all_mode": false,
  "permissions_for_ops_needed_categories": ["KILL_ANY_ITEM"]
}
```

---
## Permissions

Creative Killer supports the Fabric Permissions API.

Server administrators can grant permissions to regular players, allowing them to use Creative Killer without granting OP status.

| Permission | Description |
|---|---|
| `creative-killer.kill` | Allows killing all entities, including players and mobs, using Creative Killer. |
| `creative-killer.kill.player` | Allows killing players using Creative Killer. |
| `creative-killer.kill.mob` | Allows killing mobs using Creative Killer. |
| `creative-killer.getCK` | Allows obtaining the Creative Killer sword using the `/ck` command. |
| `creative-killer.kill.withAnyItem` | Allows killing entities using **any item** when `active_all_mode` is enabled. |

The general permission grants access to both player and mob targets. The specific permissions grant access only to their respective target types.

The `creative-killer.getCK` permission is required to use the `/ck` command, which gives the player a Creative Killer sword.

The `creative-killer.kill.withAnyItem` permission is only relevant when `active_all_mode` is enabled. It is checked separately from the sword permissions.

**OPs retain access to Creative Killer by default**, unless the corresponding operation category is included in `permissions_for_ops_needed_categories`. In that case, OPs must also have the required permission for that operation.

Regular players always need the required permission to perform an operation.

### Singleplayer
Singleplayer compatibility has not been tested with this mod and is not recommended for use, though you are certainly free to try it. If you do decide to play with this mod in singleplayer, all the provided instructions still apply. Should you encounter any issues, please [open an issue on GitHub](https://github.com/Novogodnich/Creative_killer/issues/new).

---

### Support me

*I have enough money to live, but if you want more updates, you can support me in LTC:*

`LPdWTvdipEGiYhHCdwnUpga7gR22kvLUFo`

*or BTC:*

`bc1qhypl8walkl06e3agmgjkt22wkwvcjq32ykza5z`
