package com.example.data

import android.content.Context
import com.example.game.model.CatalogEntry
import com.example.game.model.CatalogKind
import com.example.game.model.ShopItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

data class ElvargShopDefinition(
  val id: Int,
  val name: String,
  val currencyId: Int,
  val buysItems: Boolean,
  val stock: List<Pair<Int, Int>>,
)

/**
 * Loads all 33,035 real Elvarg #317 definitions from assets/{itemlist,npclist,objectlist}.txt
 * PLUS the real world_shops.json and weapon_interfaces.json extracted from olsnarf/Osrs-317.
 */
class DefinitionRepository(private val context: Context) {
  @Volatile private var items: List<CatalogEntry> = emptyList()
  @Volatile private var itemNames: Map<Int, String> = emptyMap()
  @Volatile private var npcs: List<CatalogEntry> = emptyList()
  @Volatile private var objects: List<CatalogEntry> = emptyList()
  @Volatile private var shops: List<ElvargShopDefinition> = emptyList()
  @Volatile private var weaponInterfaces: Map<Int, String> = emptyMap()
  @Volatile private var loaded = false

  val itemCount: Int get() = items.size
  val npcCount: Int get() = npcs.size
  val objectCount: Int get() = objects.size
  val shopDefinitions: List<ElvargShopDefinition> get() = shops
  val isLoaded: Boolean get() = loaded

  suspend fun ensureLoaded() {
    if (loaded) return
    withContext(Dispatchers.IO) {
      if (loaded) return@withContext
      val parsedItems = parseAssetFile("itemlist.txt", CatalogKind.ITEMS)
      val parsedNpcs = parseAssetFile("npclist.txt", CatalogKind.NPCS)
      val parsedObjects = parseAssetFile("objectlist.txt", CatalogKind.OBJECTS)
      val parsedShops = parseShopsJson("definitions/world_shops.json")
      val parsedWeapons = parseWeaponInterfacesJson("definitions/weapon_interfaces.json")
      items = parsedItems
      itemNames = parsedItems.associate { it.id to it.name }
      npcs = parsedNpcs
      objects = parsedObjects
      shops = parsedShops
      weaponInterfaces = parsedWeapons
      loaded = true
    }
  }

  fun weaponInterfaceFor(itemId: Int): String = weaponInterfaces[itemId] ?: "UNARMED"

  fun resolveShopItems(shopId: Int, priceLookup: (Int) -> Int): List<ShopItem> {
    val def = shops.firstOrNull { it.id == shopId } ?: return emptyList()
    return def.stock.map { (id, amount) ->
      ShopItem(
        itemId = id,
        name = itemName(id),
        stock = amount.coerceAtMost(999_999),
        price = priceLookup(id),
      )
    }
  }

  fun itemName(itemId: Int): String =
    itemNames[itemId] ?: when (itemId) {
      995 -> "Coins"
      315 -> "Shrimps"
      379 -> "Lobster"
      385 -> "Shark"
      386 -> "Shark (noted)"
      526 -> "Bones"
      12746 -> "Mysterious emblem"
      1163 -> "Rune full helm"
      1171 -> "Wooden shield"
      1127 -> "Rune platebody"
      1079 -> "Rune platelegs"
      1201 -> "Rune kiteshield"
      12954 -> "Dragon defender"
      1215 -> "Dragon dagger"
      5698 -> "Dragon dagger(p++)"
      1277 -> "Bronze sword"
      1321 -> "Bronze scimitar"
      1333 -> "Rune scimitar"
      4587 -> "Dragon scimitar"
      4151 -> "Abyssal whip"
      4153 -> "Granite maul"
      9185 -> "Rune crossbow"
      11235 -> "Dark bow"
      11785 -> "Armadyl crossbow"
      9244 -> "Dragonstone bolts(e)"
      11212 -> "Dragon arrow"
      11802 -> "Armadyl godsword"
      11804 -> "Bandos godsword"
      11806 -> "Saradomin godsword"
      11808 -> "Zamorak godsword"
      13652 -> "Dragon claws"
      1712 -> "Amulet of glory(4)"
      1725 -> "Amulet of strength"
      4089 -> "Mystic hat"
      4091 -> "Mystic robe top"
      4093 -> "Mystic robe bottom"
      4095 -> "Mystic gloves"
      4097 -> "Mystic boots"
      2503 -> "Black d'hide body"
      2497 -> "Black d'hide chaps"
      2491 -> "Black d'hide vamb"
      4131 -> "Rune boots"
      6568 -> "Obsidian cape"
      2431 -> "Saradomin brew(1)"
      2435 -> "Prayer potion(4)"
      2437 -> "Super attack(4)"
      2441 -> "Super strength(4)"
      2443 -> "Super defence(4)"
      2445 -> "Ranging potion(4)"
      3041 -> "Magic potion(4)"
      8007 -> "Varrock teleport"
      8008 -> "Lumbridge teleport"
      8009 -> "Falador teleport"
      8010 -> "Camelot teleport"
      8011 -> "Ardougne teleport"
      8012 -> "Watchtower teleport"
      else -> "Item #$itemId"
    }

  fun search(kind: CatalogKind, query: String, limit: Int = 80): List<CatalogEntry> {
    val source = when (kind) {
      CatalogKind.ITEMS -> items
      CatalogKind.NPCS -> npcs
      CatalogKind.OBJECTS -> objects
    }
    val q = query.trim().lowercase()
    if (q.isEmpty()) return source.take(limit)
    val idQuery = q.toIntOrNull()
    val results = ArrayList<CatalogEntry>(limit)
    for (entry in source) {
      if ((idQuery != null && entry.id == idQuery) ||
        entry.name.lowercase().contains(q) ||
        entry.id.toString().contains(q)
      ) {
        results.add(entry)
        if (results.size >= limit) break
      }
    }
    return results
  }

  private fun parseShopsJson(assetPath: String): List<ElvargShopDefinition> {
    val list = mutableListOf<ElvargShopDefinition>()
    runCatching {
      val jsonText = context.assets.open(assetPath).bufferedReader().use { it.readText() }
      val arr = JSONArray(jsonText)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.getInt("id")
        val name = obj.optString("name", "Shop #$id")
        val currency = obj.optInt("currency", 995)
        val buys = obj.optBoolean("buys-items", true)
        val itemsArr = obj.optJSONArray("items")
        val stock = mutableListOf<Pair<Int, Int>>()
        if (itemsArr != null) {
          for (j in 0 until itemsArr.length()) {
            val itemObj = itemsArr.getJSONObject(j)
            stock.add(itemObj.getInt("id") to itemObj.optInt("amount", 10))
          }
        }
        list.add(ElvargShopDefinition(id, name, currency, buys, stock))
      }
    }
    return list
  }

  private fun parseWeaponInterfacesJson(assetPath: String): Map<Int, String> {
    val map = HashMap<Int, String>(1200)
    runCatching {
      val jsonText = context.assets.open(assetPath).bufferedReader().use { it.readText() }
      val arr = JSONArray(jsonText)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        val id = obj.optInt("item-id", -1)
        val iface = obj.optString("interface", "UNARMED")
        if (id >= 0) map[id] = iface
      }
    }
    return map
  }

  private fun parseAssetFile(fileName: String, kind: CatalogKind): List<CatalogEntry> {
    val result = ArrayList<CatalogEntry>(10_000)
    runCatching {
      context.assets.open(fileName).bufferedReader().useLines { lines ->
        lines.forEach { raw ->
          val line = raw.trim()
          if (line.isEmpty()) return@forEach
          val sep = line.lastIndexOf(" - ")
          if (sep <= 0) return@forEach
          val name = line.substring(0, sep).trim()
          val id = line.substring(sep + 3).trim().toIntOrNull() ?: return@forEach
          if (name.isNotEmpty()) {
            result.add(CatalogEntry(id = id, name = name, kind = kind))
          }
        }
      }
    }
    return result
  }
}
