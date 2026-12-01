package de.emgeem.daplayer.model;

public class RadioStation {

    private String name;
    private String url;
    private String genre;
    private String logo;
    private boolean logoChecked;

    public RadioStation() {}

    public RadioStation(String name, String url) {
        this.name = name;
        this.url = url;
    }

    public Track toTrack() {
        Track track = new Track(url);
        track.setTitle(getDisplayName());
        return track;
    }

    public String getDisplayName() {
        return name != null && !name.isBlank() ? name.trim() : url;
    }
    
    public String getName() {
        return name;
    }
    public String getUrl() {
        return url;
    }
    public String getGenre() {
        return genre;
    }
    public void setName(String name) {
        this.name = name;
    }
    public void setGenre(String genre) {
        this.genre = genre;
    }
    public String getLogo() {
        return logo;
    }
    public boolean isLogoChecked() {
        return logoChecked;
    }
    public void setLogo(String logo) {
        this.logo = logo;
        this.logoChecked = true;
    }
}
