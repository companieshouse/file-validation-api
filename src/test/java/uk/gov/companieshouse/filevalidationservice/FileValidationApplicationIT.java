package uk.gov.companieshouse.filevalidationservice;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.companieshouse.logging.util.LogContextProperties.REQUEST_ID;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoCursor;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.MongoIterable;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(FileValidationApplicationIT.MockMongoConfiguration.class)
class FileValidationApplicationIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn200FromGetHealthEndpoint() throws Exception {
        this.mockMvc.perform(get("/healthcheck")
                        .header(REQUEST_ID.value(), "request_id"))
                .andDo(print())
                .andExpect(status().isOk())
                .andExpect(content().json("{\"status\":\"UP\"}"));
    }

    @TestConfiguration
    static class MockMongoConfiguration {

        @Bean
        MongoClient mongoClient() {
            MongoClient mongoClient = mock(MongoClient.class);
            MongoDatabase mongoDatabase = mock(MongoDatabase.class);
            MongoIterable<String> databases = mock(MongoIterable.class);
            MongoCursor<String> databaseCursor = mock(MongoCursor.class);

            when(mongoClient.listDatabaseNames()).thenReturn(databases);
            when(databases.iterator()).thenReturn(databaseCursor);
            when(databaseCursor.hasNext()).thenReturn(false);
            when(mongoClient.getDatabase(anyString())).thenReturn(mongoDatabase);
            when(mongoDatabase.runCommand(any(Document.class)))
                    .thenReturn(new Document("maxWireVersion", 1));

            return mongoClient;
        }
    }
}