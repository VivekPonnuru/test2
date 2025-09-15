package com.progressrail.lts.events.ms.support;

import java.util.List;
import java.util.regex.Pattern;

public class EventServiceConstants {

    public static final String DEFAULT_USER = "svc_lts_events";
    public static final String META_TAG_CODE_DEFERRED = "Deferred";

    public static final String EVENT_NOT_AVAILABLE = "Event is not available for event uuid : %s";
    public static final String EVENT_MANDATORY = "Event should not be null or empty";

    public static final String EVENT_WORK_ITEM_NOT_AVAILABLE = "Event work item is not available for uuid : %s";

    public static final String EVENT_WORK_ITEM_MANDATORY = "Event work item should not be null or empty";
    public static final String MASTER_DATA_SERVICE_NOT_AVAILABLE = "Master data service is not available";

    public static final String EVENT_COMMENT_NOT_AVAILABLE = "Event comment is not available for uuid : %s";

    public static final String EVENT_PART_NOT_AVAILABLE = "Event part is not available for uuid : %s";

    public static final String EVENT_TYPE_NOT_AVAILABLE = "Event type is not available for uuid : %s";

    public static final String EVENT_TYPE_MANDATORY = "Event type should not be null or empty";

    public static final String MODIFICATION_TYPE_NOT_AVAILABLE = "Modification type is not available for uuid : %s";


    public static final String EVENT_COMMENTS_NOT_AVAILABLE_FOR_EVENT = "Event comments are not available for event uuid : %s";

    public static final String WORK_ITEM_TYPE_CODE_SH = "SH";

    public static final String WORK_ITEM_TYPE_CODE_ST = "ST";

    public static final String WORK_ITEM_TYPE_CODE_SD = "SD";

    public static final String WORK_ITEM_TYPE_CODE_RD = "RD";

    public static final String WORK_ITEM_TYPE_CODE_RF = "RF";

    public static final String WORK_ITEM_TYPE_CODE_UNSC = "UNSC";

    public static final String WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_CODE = "Work item type is not available for code : %s";
    public static final String UNIT_IS_ALREADY_SHOPPED = "Unit is already SHOPPED and cannot be added to shop count";

    public static final String EVENT_TYPE_CODE_SHOPPING = "SHOPPING";
    public static final String EVENT_TYPE_CODE_DSF = "DSF";
    public static final String WORK_ITEM_TYPE_CODE_DSF = "DSF";

    public static final String EVENT_TYPE_CODE_SCHEDULED = "SCHEDULED";

    public static final String EVENT_TYPE_CODE_UNSCHEDULED = "UNSCHEDULED";

    public static final String EVENT_TYPE_SHOULD_BE_SHOPPING = "Event type should be SHOPPING";

    public static final String MODIFICATION_IS_NOT_AVAILABLE = "Modification is not available for uuid: %s";

    public static final String MODIFICATION_TYPE_MANDATORY = "Modification type should not be null or empty";

    public static final String MODIFICATION_UUID_SHOULD_SAME = "Modification UUID in URL %s and request %s should be same";

    public static final String MODIFICATION_TYPE_UUID_SHOULD_SAME = "Modification type UUID in URL %s and request %s should be same";

    public static final String MODIFICATION_MANDATORY = "Modification should not be null or empty";

    public static final String EVENT_TYPE_CODE_MODIFICATION = "MODIFICATION";

    public static final String WORK_ITEM_CODE_MD = "MD";

    public static final String CREATE_EVENT_FROM_MODIFICATION = "Create event from modification";

    public static final String SVC_LTS_EVENTS = "svc_lts_events";

    public static final String MODIFICATION_TYPE_STATUS_SHOULD_BE_ACTIVE = "Modification type status should be active";

    public static final String MODIFICATION_UUID_MANDATORY = "Modification uuid should not be null or empty";

    public static final String EVENT_BY_EVENT_UID_ASSET_UID_IS_NOT_AVAILABLE = "Event is not available for event uid %s and asset uid %s";

    public static final String WORK_ITEM_TYPE_NOT_AVAILABLE_FOR_UID = "Work item type is not available for UID : %s";

    public static final String SHOPPING_EVENT_EXISTS = "Already a shopping event exists for this asset";

    public static final String EVENT_PARTS_LIST_SHOULD_NOT_BE_EMPTY = "Event parts list should not be empty";

    public static final String MODIFICATIONS_NOT_FOUND_FOR_GIVEN_SEARCH_TERM = "Given search term %s not found in any modification number or description";

    public static final String WORK_ITEM_TYPE_PARAMETER_SHOPPING_TASK_UID = "shopping_task_event_type_uid";

    public static final String EVENT_WORK_ITEM_NOT_FOUND_FOR_ID = "EventWorkItem not found for eventWorkItemId: %s";

    public static final String META_TAG_PREDICT_SHORT_NAME = "PREDICT";

    public static final String PREDICTION_REASON_ERROR_MESSAGE = "Reason must be provided";

    public static final String PREDICTION_SAME_ERROR_MESSAGE = "You cannot update to same prediction";

    public static final String INVALID_PREDICTION_ERROR_MESSAGE = "Invalid meta tag code please enter proper prediction meta tag code";

    public static final String DROP_PREDICTION_ERROR_MESSAGE = "Cannot drop without having an active prediction";

    public static final int ZERO = 0;

    public static final double DEFAULT_PERCENTAGE = 0.00;

    public static final int HUNDRED = 100;

    public static final int SCALE_2 = 2;

    public static final String EVENT_WORK_ITEM_MANDATORY_ERROR_MESSAGE = "Event work item and it's uuid is mandatory";

    public static final String NO_OPEN_SHOPPING_EVENT = "No open shopping event available for UUID : %s";

    public static final String ALL_WORK_ITEMS_SHOULD_BE_CLOSED_DEFERRED = "All WorkItems should be closed or deferred for event UUID : %s";

    public static final String AUTHORIZATION = "Authorization";

    public static final String BEARER = "Bearer ";

    public static final String TOKEN_EXPIRED = "Token has expired please generate a new token";

    public static final String TOKEN_INVALID = "Token is invalid";

    public static final String TOKEN_NOT_PASSED = "Please pass the token";

    public static final String PUBLIC_KEY_FETCH_ERROR = "Failed to get JWT kid=%s from aws_kid_store_url=%s";

    public static final String INVALID_URL_ERROR = "Invalid URL provided, URL=%s";

    public static final String AWS_KID_STORE_URL = "https://cognito-idp.%s.amazonaws.com/%s/.well-known/jwks.json";

    public static final String AWS_REGION = "us-east-1";

    public static final String USER_POOLS_ID = "us-east-1_aUejM9vkq";

    public static final String NO_AUTH_ENDPOINT = "/noAuth";

    public static final String MULTIPLE_SHOPPING_EVENT_EXISTS = "Multiple shopping events exists for this asset";

    public static final String NO_ACTIVE_MODIFICATIONS = "No active modifications found.";

    public static final String NO_EVENTS_FOUND_FOR_UNIT_ID_MODIFICATION = "No events found for unitId %s with open modification";

    public static final String NO_EVENTS_FOUND_FOR_UNIT_ID = "No events found for unitId %s";

    public static final String NO_EVENTS_FOUND_FOR_UNIT_ID_WORK_ITEM_TYPE = "No open events found for unitId %s and work item type %s";


    public static final String WORK_ITEM_CODE_SH = "SH";

    public static final String SHOPPING_TYPE_NOT_FOUND = "ShoppingType not found for uuid: %s";

    public static final String FAILURE_CODES = "Failure Codes";

    public static final String TEXT_COLOR = "text_color";

    public static final String BACKGROUND_COLOR = "background_color";

    public static final String TURN_OVER_COMMENT = "Turnover comment";

    public static final String RELEASE_APPROVAL = "Release Approval";

    public static final String COMMENT_TYPE_SHOPPING = "SHOPPING";

    public static final long TWENTY_FOUR_HOURS_MILLISECONDS = 86400000;

    public static final String[] MORNING_FLEET_EVENT_TYPES = new String[]{"SHOPPING", "DYNBRAKE", "ROADFAIL", "UNSCHEDULED"};

    public static final String EVENT_DATE = "eventDate";

    public static final String MOD_CREATED_DATE = "modificationCreatedDate";

    public static final double ONE_HOUR_MILLISECONDS = 3600000;

    public static final String ROAD_FAIL_EVENT_TYPE_CODE = "ROADFAIL";

    public static final String META_TEXT_DATA_TYPE = "METATEXT";

    public static final String META_DATE_DATA_TYPE = "METADATE";


    public static final String[] DDL_DML_KEYWORDS = new String[]{"CREATE ", "DROP", "ALTER", "TRUNCATE", "COMMENT",
            "RENAME", "INSERT ", "UPDATE ", "DELETE ", "LOCK", "CALL", "EXPLAIN"};

    public static final String INVALID_SQL_QUERY = "The given string contains DDL/DML keywords, please enter only DQL query.";

    public static final short TEN = 10;

    public static final String SERIAL_NUMBER = "S.NO";

    public static final int ONE = 1;

    public static final String DYNAMIC_QUERY_REPORT = "DynamicQueryReport";
    public static final String CONTENT_TYPE = "application/octet-stream";

    public static final String HEADER_KEY_FOR_EXCEL = "Content-Disposition";

    public static final String HEADER_VALUE_FOR_EXCEL = "attachment; filename=DynamicQueryReport.xlsx";

    public static final String NO_RECORDS_FOUND = "No Records Found for the given query";

    public static final String FETCH_LESS_NUMBER_OF_RECORDS = "Fetch data with less number of rows and columns to avoid out of memory issue";

    public static final String ERROR_OCCURRED_EXPORT = "An error has occurred while generating the report, please contact the support team";

    public static final int TIME_PERIOD_MORNING_REPORT_SHOP = 30;

    public static final int NUMBER_365 = 365;

    public static final int NUMBER_ONE = 1;

    public static final String DYNBRAKE_EVENT_TYPE_CODE = "DYNBRAKE";

    public static final String RAILROAD_DEFECT_LEVEL = "Railroad Defect Level";

    public static final String EMPTY_STRING = "";

    public static final String UNSC = "UNSC";

    public static final String DYN = "DYN";

    public static final String ATTACHMENT = "attachment";

    public static final String DSF_EVENT_CLOSED = "DSF event closed";

    public static final String EVENT_WORK_ITEM_META_TAGS_DELETE_FAILED = "Event work item meta tags delete failed";

    public static final String DEFERRED_WORK_ITEM_TYPE_PARAMETER = "defered_metacode_id";

    public static final String INCIDENT_CREATE = "incident_create";

    public static final String DATE_FORMAT = "yyyy-MM-dd";

    public static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH.mm.ss z";

    public static final String ZERO_HOURS = "00.00.00";

    public static final String UTC_TIME_ZONE = "UTC";

    public static final String MISC_EVENT_TYPE_CODE = "MISC";

    public static final String RR_DEFECT_LEVEL_TAG = "CUSTFAIL=1";

    public static final String RR_FAILURE_CODE_TAG = "CUSTFAIL=2";

    public static final String META_TAG_CUSTFAIL_SHORT_NAME = "CUSTFAIL";

    public static final String META_TAG_FAILOLD_SHORT_NAME = "FAILOLD";

    public static final String META_TAG_TRACKING_SHORT_NAME = "TRACKING";

    public static final String RR_UNIQUE_IDENTIFIER_TAG = "TRACKING=4";

    public static final String WHITE_SPACE = " ";

    public static final String NO_DATA_EXISTS = "No data exist – RR import.";

    public static final String[] BAD_ACTOR_EVENT_TYPES = new String[]{"DYNBRAKE", "ROADFAIL"};

    public static final int BAD_ACTOR_TIME_PERIOD_90 = 90;

    public static final int BAD_ACTOR_TIME_PERIOD_60 = 60;

    public static final String WORK_ITEM_TYPE_CODE_BA = "BA";

    public static final String[] BAD_ACTOR_ORG_CODES = new String[]{"BNSF", "KCSM", "KCS", "CP"};

    public static final String EXCEL_IMPROPER_FORMAT = "Excel file in improper format";
    public static final String EMPTY_EXCEL_FILE  = "Excel file is empty";

    public static final String[] WORK_ITEM_CODES_MODS = new String[]{"MD", "SI", "PC", "FT"};

    public static final String[] WORK_ITEM_CODES_MODS_WITHOUT_MD = new String[]{"SI", "PC", "FT"};

    public static final String PARTS_CHANGE_OUT_WORK_ITEM_CODE = "PC";

    public static final String[] WORK_ITEM_CODES_STANDARD_TASKS = new String[]{"ST", "BA", "IN", "REL"};

    public static final List<String> IMPORT_EVENTS_HEADERS_LIST = List.of("UNIT ID", "EVENT TYPE CODE", "RR DEFECT LEVEL", "RR FAIL CODE", "FAILURE DESCRIPTION", "FAILURE DATE AND TIME", "FAILURE LOCATION", "CREATED USER ID", "RELEASE DATE TIME", "REPAIR LOCATION", "REPAIR DESCRIPTION", "RELEASE USER ID", "COMMENT TEXT");

    public static final String EXCEL_HEADERS_IMPROPER_FORMAT = "Excel headers are improperly formatted.";

    public static final String IMPORT_CAUSE_UNIT_ID = "Unit id is empty or blank.";

    public static final String IMPORT_CAUSE_EVENT_TYPE = "Event type is not any of these %s";

    public static final String IMPORT_CAUSE_MISSING_UNIT = "Unit is not present in our database";

    public static final String DEFAULT_TIMEZONE = "CDT";

    public static final String UUID_REGEX = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[1-5][0-9a-fA-F]{3}-[89abAB][0-9a-fA-F]{3}-[0-9a-fA-F]{12}$";

    public static final String ERROR_EVENT_TYPE_CODE = "Event type code cannot be null or empty";

    public static final String ERROR_CREATED_BY = "Created by cannot be null or empty";

    public static final String ERROR_WORKITEM_CODE = "WorkItem code cannot be null or empty";

    public static final String ERROR_WORKITEM_TYPE_PARAMETER = "WorkItem type parameter cannot be null or empty";

    public static final String ERROR_EVENT_TYPE_NULL = "EventType should not be null or empty";

    public static final String ERROR_WORK_ITEM_TYPE_NULL = "WorkItemType should not be null or empty";

    public static final String PAYLOAD_ID_URL_ID_MISMATCH = "Payload id and URL id should be match";

    public static final String ERROR_EVENT_TYPE_NOT_FOUND = "EventType not found for id: %s";

    public static final String EVENT_TYPE_DELETE_ERROR =
            "EventType cannot be deleted as it is already tagged to events/shopping type";

    public static final String WORK_ITEM_TYPE_NOT_FOUND = "WorkItemType not found";

    public static final String EVENT_WORK_ITEMS_NOT_FOUND_MESSAGE = "EventWorkItems not found";

    public static final String EVENT_TYPE_PARAMETER_LINKING_WORK_ITEM = "link_task";

    public static final String FAILED_TO_LINK_WORK_ITEMS = "Failed to link work items";

    public static final String MICROSOFT_GRAPH_URL = "https://graph.microsoft.com/.default";

    public static final String DOCUMENTS = "Documents";

    public static final String DOCUMENTS_DRIVE_NOT_FOUND_MSG = "Documents drive not found";

    public static final String UPLOAD_PREFIX = "upload-";

    public static final String FILE_UPLOADED_SUCCESSFULLY = "File uploaded successfully: ";

    public static final String FAILED_TO_UPLOAD = "Failed to upload file to SharePoint";

    public static final String MICROSOFT_GRAPH_CONFLICT_BEHAVIOR = "@microsoft.graph.conflictBehavior";

    public static final String RENAME = "rename";

    public static final String MICROSOFT_URL = "https://login.microsoft.com";

    public static final String OAUTH2_V2_TOKEN = "oauth2/v2.0/token";

    public static final String FILE_UPLOAD_SUCCESS_MESSAGE = "All files uploaded successfully to SharePoint";

    public static final String GRAPH_API_DRIVE_CHILDREN_URI_FORMAT =
            "https://graph.microsoft.com/v1.0/sites/%s/drive/root:/";

    public static final String CHILDREN_URI_FORMAT = "/%s:/children";

    public static final String IMAGE_FETCH_VALIDATION_ERROR = "Error occurred while fetching images";

    public static final String FORM_TEMPLATE =
            "client_id=%s&scope=%s&client_secret=%s&grant_type=%s";

    public static final String SCOPE = "https://graph.microsoft.com/.default";

    public static final String GRANT_TYPE = "client_credentials";

    public static final String FORM_URLENCODED = "application/x-www-form-urlencoded";

    public static final String ACCESS_TOKEN_FIELD = "access_token";

    public static final String IMAGE_DELETION_ERROR = "Error occurred while deleting image";

    public static final String IMAGE_NOT_FOUND_ERROR = "Could not find the image to delete";

    public static final Pattern WORK_ITEM_ID_PATTERN = Pattern.compile("^.*_(\\d+)\\.[^.]+$");

    public static final String MESSAGE = "message";

    public static final String METAGROUP_CLOSE = "metagroup_close";

    public static final String CREATE = "CREATE";

    public static final String CLOSE = "CLOSE";

    public static final String OTHER = "OTHER";

    public static final String METAGROUP_CREATE = "metagroup_create";

    public static final String METAGROUP_OTHER = "metagroup_other";

    public static final String EXCEPTION_WHILE_CHECKING_ALL_CREATE_METATAGCODES_FOR_WORK_ITEM_TYPE =
            "Exception occurred while checking all create metatag codes for work item type";

    public static final String ERROR_UPDATING_ROLLING_STATUS = "Error occurred while updating rolling status";


    public static final String RELEASED_TYPE = "RELEASED";

    public static final String LTS_DATA = "Lts Data";

    public static final String FAILED_TO_FETCH_EVENT_HISTORY_DETAILS = "Failed to fetch event history details";

    public static final String ROLL_STATUS_ELIGIBILITY_CHECK_FAILED = "Failed while checking eligibility for roll status";

    public static final String SHOPPING_ROLL_DESCRIPTION_TEMPLATE = "Rolled from %s to %s";

    public static final String NOT_APPLICABLE = "NA";

    public static final String EXCEL_IMPORT = "excel_import";

    public static final String NO_METATAGS = "NO_METATAGS";

    public static final String FAILURE_DATE_AFTER_RELEASE_DATE = "Failure date cannot be after release date";

    public static final String INVALID_FAILURE_TAG = "Invalid failure tag: %s";
    public static final String FAILURE_DATE_SHOULD_NOT_NULL = "Failure date cannot be null or improper format";
    public static final String INVALID_FAILURE_CODE = "Invalid metatag code";
    public  static final String INVALID_FAILURE_DATE = "FailureDateTime must be within ±10 years of the current UTC date";
    public static final String INVALID_RELEASE_DATE = "ReleaseDateTime must be within ±10 years of the current UTC date";
    public static final String MISFORMATTED_RELEASE_DATE = "ReleaseDateTime is not in the correct format.";
    public static final String INVALID_DEFAULT_RELEASEDATE = "1970-01-01 00.00.00";
    public static final String INVALID_FAILURE_DESCRIPTION = "Failure description cannot be empty";
    public static final String INVALID_FAILURE_LOCATION = "Failure location cannot be empty";
}