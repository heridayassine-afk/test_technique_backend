package com.maiia.pro.configuration;

import com.maiia.pro.service.AvailabilityCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Builds the {@link AvailabilityCalculator} from the configuration. The calculator itself stays free of Spring.
 */
@Configuration
public class AvailabilityConfiguration {

    /**
     * @param availabilityDuration {@code maiia.availability.duration}, e.g. {@code PT15M};
     *                             a zero or negative value stops the application at startup
     */
    @Bean
    public AvailabilityCalculator availabilityCalculator(
            @Value("${maiia.availability.duration}") Duration availabilityDuration) {
        return new AvailabilityCalculator(availabilityDuration);
    }
}
