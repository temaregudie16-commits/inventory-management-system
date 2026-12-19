package com.university.inventory.backend.service;

import com.university.inventory.shared.dto.ItemDTO;
import com.university.inventory.shared.dto.TransactionDTO;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface FileService {
    CompletableFuture<byte[]> exportItemsToCsv(List<ItemDTO> items);

    CompletableFuture<byte[]> exportTransactionsToCsv(List<TransactionDTO> transactions);

    CompletableFuture<byte[]> exportItemsToExcel(List<ItemDTO> items);

    List<ItemDTO> importItemsFromCsv(MultipartFile file) throws IOException;

    List<TransactionDTO> importTransactionsFromCsv(MultipartFile file) throws IOException;

    void saveFile(String fileName, byte[] content) throws IOException;

    byte[] readFile(String fileName) throws IOException;

    void deleteFile(String fileName) throws IOException;

    List<String> listFiles(String directory);
}