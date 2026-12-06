"""MockBukkit does not run Paper's legacy API remapper.

Only the unchanged static recipe-icon definitions need old enchantment field aliases.
Machine classes under test are loaded directly from the full Maven candidate JAR.
This generated source is test-only; it is never copied into the release plugin.
"""
from pathlib import Path

here = Path(__file__).resolve().parent
relative = Path('com/github/relativobr/supreme/resource/magical/SupremeAttribute.java')
source = (here/'../../src/main/java'/relative).read_text(encoding='utf-8')
aliases = {
    'PROTECTION_ENVIRONMENTAL': 'PROTECTION',
    'DURABILITY': 'UNBREAKING',
    'PROTECTION_EXPLOSIONS': 'BLAST_PROTECTION',
    'PROTECTION_FIRE': 'FIRE_PROTECTION',
    'PROTECTION_PROJECTILE': 'PROJECTILE_PROTECTION',
    'DIG_SPEED': 'EFFICIENCY',
    'LOOT_BONUS_BLOCKS': 'FORTUNE',
    'DAMAGE_ALL': 'SHARPNESS',
    'LOOT_BONUS_MOBS': 'LOOTING',
}
for old, new in aliases.items():
    assert 'Enchantment.' + old in source, old
    source = source.replace('Enchantment.' + old, 'Enchantment.' + new)
source = source.replace('import lombok.experimental.UtilityClass;\n', '').replace('@UtilityClass\n', '')
target = here/'build/generated/sources/compat'/relative
target.parent.mkdir(parents=True, exist_ok=True)
target.write_text(source, encoding='utf-8')
