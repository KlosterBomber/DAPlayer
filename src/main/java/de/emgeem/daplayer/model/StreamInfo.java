package de.emgeem.daplayer.model;

/** Infos, die ein Radiosender mitschickt (ICY); einzelne Felder können null sein. */
public record StreamInfo(String name, String genre, String description, int bitRate, String nowPlaying) {}