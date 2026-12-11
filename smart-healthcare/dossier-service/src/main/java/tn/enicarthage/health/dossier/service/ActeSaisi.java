package tn.enicarthage.health.dossier.service;

import tn.enicarthage.health.dossier.domain.LettreCle;

public record ActeSaisi(String code, LettreCle lettreCle, int coefficient) {
}
