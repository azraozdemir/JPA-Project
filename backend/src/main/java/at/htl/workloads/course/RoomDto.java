package at.htl.workloads.course;

import at.htl.model.course.Room;

/**
 * Antwort-DTO für einen Raum. Resources geben DTOs zurück, nie Entities.
 */
public record RoomDto(Long id, String name, int capacity) {

    public static RoomDto from(Room room) {
        return new RoomDto(room.getId(), room.getName(), room.getCapacity());
    }
}
