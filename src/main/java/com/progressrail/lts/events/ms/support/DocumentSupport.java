package com.progressrail.lts.events.ms.support;

import com.progressrail.lts.events.common.dto.DriveItemsResponseDTO;
import com.progressrail.lts.events.common.dto.TempURLResponseDTO;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemImage;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

public class DocumentSupport {

    public static List<TempURLResponseDTO> mapDriveItemResponseToTempURLResponse(DriveItemsResponseDTO driveItemsResponseDTO) {
        List<TempURLResponseDTO> response = new ArrayList<>();
        driveItemsResponseDTO.getValue().forEach(v -> {
            TempURLResponseDTO tempURLResponseDTO = new TempURLResponseDTO();
            tempURLResponseDTO.setTempUrl(v.getDownloadUrl());
            tempURLResponseDTO.setName(v.getName());
            tempURLResponseDTO.setItemId(v.getId());
            tempURLResponseDTO.setSize(v.getSize());

            response.add(tempURLResponseDTO);
        });

        return response;
    }

    public static EventWorkItemImage buildEventWorkItemImage(EventWorkItem eventWorkItem, String createdBy, Long imageSequenceId, String generatedFilename) {
        EventWorkItemImage eventWorkItemImage = new EventWorkItemImage();
        eventWorkItemImage.setEventWorkItemImageId(imageSequenceId);
        eventWorkItemImage.setEventWorkitem(eventWorkItem);
        eventWorkItemImage.setEvent(eventWorkItem.getEvent());
        eventWorkItemImage.setUuid(UUID.randomUUID());
        eventWorkItemImage.setShoppingEvent(eventWorkItem.getShoppingEvent());
        eventWorkItemImage.setStatus(StatusList.Active.name());
        eventWorkItemImage.setDeleted(Boolean.FALSE);
        eventWorkItemImage.setImageUrl(generatedFilename);
        eventWorkItemImage.setCreatedBy(createdBy);
        eventWorkItemImage.setCreatedDate(new Date());
        eventWorkItemImage.setLastUpdatedDate(new Date());
        eventWorkItemImage.setLastUpdatedBy(createdBy);
        return eventWorkItemImage;
    }

    public static String getFileExtension(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (ObjectUtils.isNotEmpty(originalFilename) && originalFilename.contains(".")) {
            return originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
        }
        return "";
    }

    public static String getFileName(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (ObjectUtils.isNotEmpty(originalFilename) && originalFilename.contains(".")) {
            return originalFilename.substring(0, originalFilename.lastIndexOf("."));
        }
        return ObjectUtils.isNotEmpty(originalFilename) ? originalFilename : "";
    }

    public static String getAccessToken(String tenantId, String clientId, String clientSecret) throws Exception {

        String url = String.join("/", MICROSOFT_URL, tenantId, OAUTH2_V2_TOKEN);

        String form = String.format(FORM_TEMPLATE,
                URLEncoder.encode(clientId, StandardCharsets.UTF_8),
                URLEncoder.encode(SCOPE, StandardCharsets.UTF_8),
                URLEncoder.encode(clientSecret, StandardCharsets.UTF_8),
                URLEncoder.encode(GRANT_TYPE, StandardCharsets.UTF_8)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header(HttpHeaders.CONTENT_TYPE, FORM_URLENCODED)
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());

        String body = response.body();
        return new org.json.JSONObject(body).getString(ACCESS_TOKEN_FIELD);
    }
}
