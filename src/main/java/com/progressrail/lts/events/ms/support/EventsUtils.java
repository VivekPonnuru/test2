package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Component
public class EventsUtils {

    /**
     * Get UUID from String
     *
     * @param uuid UUID
     * @return UUID
     */
    public UUID getUuidFromString(String uuid) {
        return StringUtils.isNotBlank(uuid) ? UUID.fromString(uuid) : null;
    }

    /**
     * Get String from UUID
     *
     * @param uuid UUID
     * @return String
     */
    public String getStringFromUuid(UUID uuid) {
        return Objects.nonNull(uuid) ? String.valueOf(uuid) : null;
    }

    public int daysBetween(Date d1, Date d2){
        return (int)( (d2.getTime() - d1.getTime()) / (1000 * 60 * 60 * 24));
    }

    public double round(double value, int places) {
        if (places < 0) throw new IllegalArgumentException();

        BigDecimal bd = BigDecimal.valueOf(value);
        bd = bd.setScale(places, RoundingMode.HALF_UP);
        return bd.doubleValue();
    }

    public Date removeTime(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    public boolean isNullOrZero(Long i){
        return Objects.isNull(i) || i.longValue() == 0L;
    }

}
