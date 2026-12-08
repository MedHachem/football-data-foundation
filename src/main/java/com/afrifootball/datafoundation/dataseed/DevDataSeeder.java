package com.afrifootball.datafoundation.dataseed;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Loads the dev mock dataset on startup - gated by BOTH the {@code dev} profile and
 * {@code app.seed.mock-data.enabled} (see {@link SeedProperties}), so a single
 * misconfiguration can't load synthetic data into an environment that shouldn't have it.
 *
 * <p>Idempotent across restarts: it checksums the seed CSV files and compares against
 * {@code dev_seed_metadata}, only reseeding when the files changed or
 * {@code app.seed.mock-data.force-reseed=true} is set.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "app.seed.mock-data", name = "enabled", havingValue = "true")
class DevDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DevDataSeeder.class);

    private final DevDataSeedService seedService;
    private final SeedProperties properties;

    DevDataSeeder(DevDataSeedService seedService, SeedProperties properties) {
        this.seedService = seedService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        String location = properties.getLocation();
        String currentChecksum = seedService.computeChecksum(location);
        String loadedChecksum = seedService.loadedChecksum();

        if (!properties.isForceReseed() && currentChecksum.equals(loadedChecksum)) {
            log.info("Dev mock dataset already loaded and unchanged (checksum {}), skipping reseed.", currentChecksum);
            return;
        }

        log.info("Loading dev mock dataset from {} ({})", location,
                loadedChecksum == null ? "first load" : "seed files changed or force-reseed set, reloading");
        seedService.reseed(location);
        seedService.recordSeedMetadata(currentChecksum, seedService.countSeedFiles(location));
        log.info("Dev mock dataset load complete.");
    }
}
