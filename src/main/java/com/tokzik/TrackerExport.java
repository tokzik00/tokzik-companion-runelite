package com.tokzik;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.StandardCopyOption;
import java.util.function.BooleanSupplier;
import net.runelite.client.util.Filepath;

final class TrackerExport {
 private TrackerExport() {}
 static void write(Filepath target, String json, BooleanSupplier current) throws IOException {
  if (!current.getAsBoolean()) {
   return;
  }
  target.getParent().createDirectories();
  Filepath temp = target.getParent().createTempFile("tokzik-", ".tmp");
  try {
   temp.write(json);
   if (!current.getAsBoolean()) {
    return;
   }
   try {
    temp.moveTo(target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
   } catch (AtomicMoveNotSupportedException e) {
    temp.moveTo(target, StandardCopyOption.REPLACE_EXISTING);
   }
  } finally {
   temp.deleteIfExists();
  }
 }
}
