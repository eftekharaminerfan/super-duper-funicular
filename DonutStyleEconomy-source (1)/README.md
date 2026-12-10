# DonutStyleEconomy (source project)

A single-plugin starter for a DonutSMP-inspired economy:
- `/shop` uses the Vault economy provider (EssentialsX can provide money).
- `/sell` opens a sell GUI; click a listed stack to sell that material, or click the emerald to sell all configured materials.
- `/shardshop` spends this plugin's independent Shards balance.
- `/shards`, `/shards give <player> <amount>`, `/shards take <player> <amount>`.
- PvP kills award newly generated Shards; victims lose nothing.
- Mining configured ores can randomly award Shards with a cooldown.

## Important
This is a starter implementation, not a pixel-perfect recreation of DonutSMP. The supplied recording shows a Shard Shop inventory with enchanted Netherite gear and prices such as 750 Shards; those example items are included. The exact full Quick Buy catalogue, category layout, search/sort and transaction-history system require further configuration/development.

## Dependencies
- Paper 26.2
- Vault
- An economy provider registered through Vault (e.g. EssentialsX)

Shard balances are stored separately in `plugins/DonutStyleEconomy/shards.yml`.

## Build
Install Java 25 and Maven. Run `mvn package`. The JAR will be in `target/DonutStyleEconomy-1.0.0.jar`.

The Paper API version in `pom.xml` may need to be adjusted to the exact Paper 26.2 build exposed by your host's Maven repository. Build and test on a copy of your server first.

## Install
1. Back up the server.
2. Stop it.
3. Remove/disable DonutShopPlus and ShardCore to avoid duplicate `/shop` and `/shards` commands. Keep EssentialsX and Vault.
4. Upload the built JAR to `plugins/`.
5. Start server and edit `plugins/DonutStyleEconomy/config.yml`.
6. Restart after editing config.
