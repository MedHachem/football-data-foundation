package com.afrifootball.datafoundation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;

import com.afrifootball.datafoundation.bingo.service.BingoProperties;
import com.afrifootball.datafoundation.dataseed.SeedProperties;

/**
 * Entry point for the football data foundation service.
 *
 * <p>This application owns the reference data model shared by every game on the platform
 * (Football Bingo, Contextinho, Possession Play): countries, players, clubs, competitions,
 * seasons, career history, trophies and data provenance.
 *
 * <p>Football Bingo (the {@code com.afrifootball.datafoundation.bingo} package) is the
 * first game, built on top of this foundation rather than inside it - it references
 * existing football entities by FK and calls the existing services, but owns its own
 * tables/entities/rules and could be extracted into a separate deployable later without
 * the foundation itself changing.
 */
@SpringBootApplication
@EnableCaching
@EnableConfigurationProperties({SeedProperties.class, BingoProperties.class})
public class FootballDataFoundationApplication {

    public static void main(String[] args) {
        SpringApplication.run(FootballDataFoundationApplication.class, args);
    }
}
