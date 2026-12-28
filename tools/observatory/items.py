"""Regenerate this mod's 61 basic items, the in-hand models and the catalogue."""
from iconlib import *
import materials,rituals,instruments,relic_models
def build():
    sprites={}
    def add(key,fn,**kwargs):
        assert key not in sprites
        sprites[key]=sprite(key,fn,**kwargs)
    for m in (rituals,materials,instruments):m.assemble(add)
    assert len(sprites)==61
    assert all(key in sprites for key in (f.stem for f in T.glob("*.png")) if not key.startswith(('gear_','module_')))
    relic_models.build()
    order=('liber astrolabe dawn_dial dusk_dial quiet_dial moon_lens dispatch return_scroll vigil_scroll dawn_scroll '
      'time_sand space_dust time_crystal void_crystal time_fragment time_diamond chronostice_petals paradox_dust prismatic_dust '
      'chrono_ingot space_alloy spacetime_alloy brass_plate memory_foil horizon_plate light_spool resonant_wire space_coil orbital_gear '
      'stasis_pearl time_capsule void_pearl void_frame chronoplasm_bucket yesterday tomorrow midnight eternity star_core zenith_prism '
      'hourglass_1 hourglass_2 hourglass_3 wristwatch grand_watch fate_pocket_watch eternal_watch backtrack_compass memory_locket '
      'time_wand phase_wand rift_key echo_seal umbra_seal abyss_seal anchor remote spectacles time_wings space_wings spacetime_wings').split()
    assert len(order)==len(set(order))==len(sprites)
    sheet([sprites[k] for k in order],Path(__file__).resolve().parents[2]/'docs/atelier.png',9,3)
    print('Rebuilt',len(sprites),'items and 11 solid models')
if __name__=='__main__':build()
