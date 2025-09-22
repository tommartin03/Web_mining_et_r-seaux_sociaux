package org.example;

import com.mongodb.client.model.Accumulators;
import com.mongodb.client.model.Aggregates;
import com.mongodb.client.model.Sorts;
import com.mongodb.client.model.Filters;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.CSVParserBuilder;
import com.opencsv.exceptions.CsvValidationException;
import com.mongodb.client.*;
import org.bson.Document;

import java.io.FileReader;
import java.io.IOException;
import java.util.Arrays;

public class Main {
    public static void main(String[] args) {
        String csvFile = "src/main/resources/019HexaSmal.csv";
        String uri = "mongodb://localhost:27017";
        String dbName = "codes_postaux";
        String collectionName = "communes";

        try (MongoClient mongoClient = MongoClients.create(uri);
             CSVReader reader = new CSVReaderBuilder(new FileReader(csvFile))
                     .withCSVParser(new CSVParserBuilder().withSeparator(';').build())
                     .build()) {

            MongoDatabase db = mongoClient.getDatabase(dbName);
            MongoCollection<Document> collection = db.getCollection(collectionName);

            String[] header = reader.readNext();
            if (header == null) {
                System.err.println("Fichier CSV vide !");
                return;
            }

            String[] line;
            int count = 0;
            while ((line = reader.readNext()) != null) {
                Document doc = new Document();
                for (int i = 0; i < header.length; i++) {
                    doc.append(header[i].trim(), line[i].trim());
                }
                collection.insertOne(doc);
                count++;
            }
            System.out.println(count + " documents insérés.");


            // Liste des villes pour un code postal donné
            String codePostalRecherche = "41250";
            System.out.println("\nVilles pour le code postal " + codePostalRecherche + " :");
            collection.find(Filters.eq("Code_postal", codePostalRecherche))
                    .forEach(doc -> System.out.println(doc.getString("Nom_de_la_commune")));

            // Code postal le plus fréquent
            AggregateIterable<Document> result = collection.aggregate(Arrays.asList(
                    Aggregates.match(Filters.exists("Code_postal", true)),
                    Aggregates.group("$Code_postal", Accumulators.sum("count", 1)),
                    Aggregates.sort(Sorts.descending("count")),
                    Aggregates.limit(1)
            ));

            Document top = result.first();
            if (top != null) {
                System.out.println("\nCode postal le plus fréquent : "
                        + top.getString("_id")
                        + " (" + top.getInteger("count") + " villes)");
            }

        } catch (IOException e) {
            e.printStackTrace();
        } catch (CsvValidationException e) {
            throw new RuntimeException(e);
        }
    }
}
