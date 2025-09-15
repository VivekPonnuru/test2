package com.progressrail.lts.events.ms.crud.service;

import com.azure.identity.ClientSecretCredential;
import com.azure.identity.ClientSecretCredentialBuilder;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.gson.JsonPrimitive;
import com.microsoft.graph.authentication.IAuthenticationProvider;
import com.microsoft.graph.authentication.TokenCredentialAuthProvider;
import com.microsoft.graph.http.GraphServiceException;
import com.microsoft.graph.models.*;
import com.microsoft.graph.requests.DriveCollectionPage;
import com.microsoft.graph.requests.GraphServiceClient;
import com.microsoft.graph.tasks.LargeFileUploadResult;
import com.microsoft.graph.tasks.LargeFileUploadTask;
import com.progressrail.lts.events.common.dto.DriveItemsResponseDTO;
import com.progressrail.lts.events.common.dto.TempURLResponseDTO;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItem;
import com.progressrail.lts.events.ms.crud.jpa.entity.EventWorkItemImage;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemImageRepository;
import com.progressrail.lts.events.ms.crud.jpa.repository.EventWorkItemRepository;
import com.progressrail.lts.events.ms.crud.service.exception.ApplicationException;
import com.progressrail.lts.events.ms.crud.service.exception.ResourceNotFoundException;
import com.progressrail.lts.events.ms.crud.service.exception.ValidationException;
import com.progressrail.lts.events.ms.support.StatusList;
import okhttp3.Request;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.*;

import static com.progressrail.lts.events.ms.support.DocumentSupport.*;
import static com.progressrail.lts.events.ms.support.EventServiceConstants.*;

@Service
public class DocumentService {

    @Value("${sharepoint.client-id}")
    private String clientId;

    @Value("${sharepoint.client-secret}")
    private String clientSecret;

    @Value("${sharepoint.tenant-id}")
    private String tenantId;

    @Value("${sharepoint.folder-path}")
    private String folderPath;

    @Value("${sharepoint.site-path}")
    private String sitePath;

    @Autowired
    private EventWorkItemRepository eventWorkItemRepository;

    @Autowired
    private EventWorkItemImageRepository eventWorkItemImageRepository;


    public GraphServiceClient<Request> authenticate() {
        // Build Azure AD client credentials using service principal details
        ClientSecretCredential credential = new ClientSecretCredentialBuilder()
                .clientId(clientId)
                .clientSecret(clientSecret)
                .tenantId(tenantId)
                .build();

        // Define required permission scopes for Microsoft Graph API
        List<String> scopes = Collections.singletonList(MICROSOFT_GRAPH_URL);

        // Create authentication provider that will handle token acquisition
        IAuthenticationProvider authProvider = new TokenCredentialAuthProvider(scopes, credential);

        // Build and return the Microsoft Graph client with authentication configured
        return GraphServiceClient.builder().authenticationProvider(authProvider).buildClient();
    }

    public void upload(MultipartFile[] files, Long eventWorkItemId, String createdBy) {

        // Authenticate with Microsoft Graph API
        GraphServiceClient<Request> graphClient = authenticate();

        File tempFile = null;
        try {
            List<EventWorkItemImage> eventWorkItemImageList = new ArrayList<>();
            // Create temporary file to store upload content
            for (MultipartFile file : files) {
                tempFile = File.createTempFile(UPLOAD_PREFIX, Objects.requireNonNull(file.getOriginalFilename()));
                file.transferTo(tempFile);

                // Generate unique identifiers for the file
                Long imageSequenceId = eventWorkItemImageRepository.getNextImageSequenceId();
                String fileExtension = getFileExtension(file);
                String fileName = getFileName(file);
                // Create a unique filename using original name + image sequence ID + extension
                String generatedFilename = fileName + "_" + imageSequenceId + fileExtension;
                // Upload file to Microsoft SharePoint
                DriveItem uploaded = uploadFile(graphClient, tempFile.getAbsolutePath(), folderPath, generatedFilename, eventWorkItemId);

                if (ObjectUtils.isNotEmpty(uploaded)) {
                    EventWorkItem eventWorkItem = eventWorkItemRepository.findById(eventWorkItemId).get();
                    EventWorkItemImage eventWorkItemImage = buildEventWorkItemImage(eventWorkItem, createdBy, imageSequenceId, generatedFilename);
                    eventWorkItemImageList.add(eventWorkItemImage);
                    System.out.println(FILE_UPLOADED_SUCCESSFULLY + uploaded.name);
                } else {
                    throw new ApplicationException(FAILED_TO_UPLOAD);
                }
            }
            // Save all image metadata
            eventWorkItemImageRepository.saveAll(eventWorkItemImageList);
        } catch (Exception e) {
            throw new ApplicationException(FAILED_TO_UPLOAD, e);
        } finally {
            if (ObjectUtils.isNotEmpty(tempFile) && tempFile.exists()) {
                tempFile.delete();
            }
        }
    }

    private DriveItem uploadFile(GraphServiceClient<Request> graphClient,
                                 String filePath,
                                 String destinationPath,
                                 String fileName, Long eventWorkItemId) throws IOException {

        String siteResource = String.format("%s", sitePath);

        // Fetch site details using Microsoft Graph API
        Site site = graphClient
                .customRequest(siteResource, Site.class)
                .buildRequest()
                .get();
        String siteId = site.id;

        // Retrieve all drives associated with the site
        DriveCollectionPage drives = graphClient.sites(siteId).drives().buildRequest().get();

        // Filter and select the "Documents" drive from the list of available drives
        Drive targetDrive = drives.getCurrentPage().stream()
                .filter(d -> DOCUMENTS.equalsIgnoreCase(d.name))
                .findFirst()
                .orElseThrow(() -> new RuntimeException(DOCUMENTS_DRIVE_NOT_FOUND_MSG));
        String driveId = targetDrive.id;

        File file = new File(filePath);
        try (InputStream fileStream = new FileInputStream(file)) {

            // Upload session properties
            DriveItemUploadableProperties properties = new DriveItemUploadableProperties();
            properties.additionalDataManager().put(MICROSOFT_GRAPH_CONFLICT_BEHAVIOR, new JsonPrimitive(RENAME));

            DriveItemCreateUploadSessionParameterSet params =
                    DriveItemCreateUploadSessionParameterSet.newBuilder()
                            .withItem(properties)
                            .build();

            String uploadPath = destinationPath + "/" + eventWorkItemId + "/" + fileName;

            UploadSession uploadSession = graphClient
                    .sites(siteId)
                    .drives(driveId)
                    .root()
                    .itemWithPath(uploadPath)
                    .createUploadSession(params)
                    .buildRequest()
                    .post();

            LargeFileUploadTask<DriveItem> uploadTask = new LargeFileUploadTask<>(
                    uploadSession, graphClient, fileStream, file.length(), DriveItem.class
            );

            // Upload the file
            LargeFileUploadResult<DriveItem> uploadResult = uploadTask.upload(0, null);
            return uploadResult.responseBody;
        } catch (Exception e) {
            throw e;
        }
    }

    public List<TempURLResponseDTO> fetchTempUrlsForEventWorkItem(String eventWorkItemId) {
        try {
            HttpClient client = HttpClient.newHttpClient();

            // Authenticate and get Microsoft Graph client
            GraphServiceClient<Request> graphClient = authenticate();
            String siteResource = String.format("%s", sitePath);

            // Execute Microsoft Graph request to get site information
            Site site = graphClient
                    .customRequest(siteResource, Site.class)
                    .buildRequest()
                    .get();
            String siteId = site.id;

            String driveURI = GRAPH_API_DRIVE_CHILDREN_URI_FORMAT + folderPath + CHILDREN_URI_FORMAT;

            // Build HTTP request to get drive items (files) for the specific work item
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(String.format(driveURI, siteId, eventWorkItemId)))
                    .header(AUTHORIZATION, BEARER + getAccessToken(tenantId, clientId, clientSecret))
                    .build();


            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 404) {
                return Collections.emptyList();
            } else if (response.statusCode() == 400) {
                throw new ValidationException(IMAGE_FETCH_VALIDATION_ERROR);
            }

            ObjectMapper objectMapper = new ObjectMapper();

            // Convert Microsoft Graph response to TempURLResponseDTO
            return mapDriveItemResponseToTempURLResponse(objectMapper.readValue(response.body(), DriveItemsResponseDTO.class));
        } catch (Exception e) {
            throw new ApplicationException(IMAGE_FETCH_VALIDATION_ERROR);
        }
    }

    public void deleteEventWorkItemImage(String itemId, String name, String lastUpdatedBy) {
        try {
            // Authenticate and get Microsoft Graph client
            GraphServiceClient<Request> graphClient = authenticate();
            String siteResource = String.format("%s", sitePath);

            // Fetch site details to get the site ID
            Site site = graphClient
                    .customRequest(siteResource, Site.class)
                    .buildRequest()
                    .get();
            String siteId = site.id;

            // Delete the file from SharePoint drive using item ID
            graphClient.sites(siteId)
                    .drive()
                    .items(itemId)
                    .buildRequest()
                    .delete();

            // soft delete EventWorkItemImage
            softDeleteEventWorkItemImage(name, lastUpdatedBy);

        } catch (GraphServiceException rex) {
            if (rex.getResponseCode() == 404) {
                throw new ResourceNotFoundException(IMAGE_NOT_FOUND_ERROR);
            } else {
                throw new ValidationException(IMAGE_DELETION_ERROR);
            }
        } catch (Exception e) {
            throw new ApplicationException(IMAGE_DELETION_ERROR);
        }
    }

    private void softDeleteEventWorkItemImage(String fileName, String lastUpdatedBy) {
        try {
            String eventWorkItemIdStr = WORK_ITEM_ID_PATTERN.matcher(fileName).replaceAll("$1");

            Long eventWorkItemId = Long.valueOf(eventWorkItemIdStr);
            Optional<EventWorkItemImage> optionalImage = eventWorkItemImageRepository.findById(eventWorkItemId);

            if (optionalImage.isPresent()) {
                EventWorkItemImage image = optionalImage.get();
                image.setStatus(StatusList.InActive.name());
                image.setDeleted(true);
                image.setLastUpdatedBy(lastUpdatedBy);
                image.setLastUpdatedDate(new Date());
                eventWorkItemImageRepository.save(image);
            }
        } catch (Exception e) {
            throw new ApplicationException(IMAGE_DELETION_ERROR);
        }
    }
}
