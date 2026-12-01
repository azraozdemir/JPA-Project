/** DTOs wie im Backend (at.htl.workloads.course.RoomDto / CreateRoomDto). */
export interface RoomDto {
  id: number;
  name: string;
  capacity: number;
}

export interface CreateRoomDto {
  name: string;
  capacity: number;
}
