package Core.Engine;

import Core.Piliakalnis;

record ResourceSnapshot(int gold, int morale, int food, int population, int defense, int faith) {

    static ResourceSnapshot of(Piliakalnis p) {
        return new ResourceSnapshot(p.getGold(), p.getMorale(), p.getFood(),
                p.getPopulation(), p.getDefense(), p.getFaith());
    }
}
