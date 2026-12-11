"""Legacy 1.0/1.1 generator (chars.py / geo.py). Replaced in 1.2.0 by gen_hd.py: running it would overwrite the HD
models with the old box models, so it now only points to the new generator."""
import sys
sys.exit('gen_models.py is retired since 1.2.0: run  python3 tools/modelgen/gen_hd.py  instead.')
