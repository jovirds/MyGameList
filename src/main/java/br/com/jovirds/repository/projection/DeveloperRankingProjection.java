package br.com.jovirds.repository.projection;

public interface DeveloperRankingProjection {

    String getDeveloper();

    Long getGamesCount();

    Double getAverageRating();
}
