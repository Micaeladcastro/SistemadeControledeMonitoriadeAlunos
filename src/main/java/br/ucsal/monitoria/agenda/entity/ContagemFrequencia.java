package br.ucsal.monitoria.agenda.entity;

/**
 * RN04: como as faltas sao contadas.
 * POR_AULA: cada aula vale 1. POR_HORA_AULA: cada aula vale (duracao da aula / duracao da hora-aula).
 */
public enum ContagemFrequencia {
    POR_AULA, POR_HORA_AULA
}
