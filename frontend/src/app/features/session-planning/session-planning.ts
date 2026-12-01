/** DTOs wie im Backend (at.htl.workloads.course, at.htl.workloads.member.TrainerDto). */
export interface CourseDto {
  id: number;
  name: string;
  description: string | null;
  durationMinutes: number;
}

export interface TrainerDto {
  id: number;
  firstName: string;
  lastName: string;
  specialization: string | null;
}

export interface RoomDto {
  id: number;
  name: string;
  capacity: number;
}

export interface CreateSessionDto {
  courseId: number;
  trainerId: number;
  roomId: number;
  startTime: string;
  endTime: string;
  maxParticipants: number;
}

export interface SessionDto {
  id: number;
  courseName: string;
  trainerName: string;
  roomName: string;
  startTime: string;
  endTime: string;
  maxParticipants: number;
}

/** Formularmodell; IDs als Text, weil ein <select> immer Text liefert. */
export interface SessionModel {
  courseId: string;
  trainerId: string;
  start: string;
  end: string;
  maxParticipants: number;
  roomId: string;
}
