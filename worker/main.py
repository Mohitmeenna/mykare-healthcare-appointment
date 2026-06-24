import json
import logging
import os
import time

import requests
from kafka import KafkaConsumer
from kafka.errors import NoBrokersAvailable

logging.basicConfig(
    level=logging.INFO,
    format="%(asctime)s [%(levelname)s] %(message)s",
)
logger = logging.getLogger("notification-worker")

KAFKA_BOOTSTRAP = os.getenv("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092")
KAFKA_TOPIC = os.getenv("KAFKA_TOPIC", "appointment-events")
BACKEND_URL = os.getenv("BACKEND_URL", "http://localhost:8080")
INTERNAL_API_KEY = os.getenv("INTERNAL_API_KEY", "internal-worker-key-change-in-prod")
NOTIFICATION_DELAY_SECONDS = float(os.getenv("NOTIFICATION_DELAY_SECONDS", "2"))


def update_notification_status(appointment_id: int, status: str, details: str) -> None:
    url = f"{BACKEND_URL}/api/internal/appointments/{appointment_id}/notification-status"
    response = requests.patch(
        url,
        headers={
            "X-Internal-Api-Key": INTERNAL_API_KEY,
            "Content-Type": "application/json",
        },
        json={"status": status, "details": details},
        timeout=10,
    )
    response.raise_for_status()


def send_notification(event: dict) -> str:
  event_type = event.get("eventType", "UNKNOWN")
  user_email = event.get("userEmail", "patient")
  doctor_name = event.get("doctorName", "doctor")
  slot_start = event.get("slotStart", "")

  if event_type == "APPOINTMENT_BOOKED":
    message = (
      f"Email/SMS to {user_email}: Your appointment with {doctor_name} "
      f"at {slot_start} is confirmed."
    )
  elif event_type == "APPOINTMENT_CANCELLED":
    message = (
      f"Email/SMS to {user_email}: Your appointment with {doctor_name} "
      f"at {slot_start} has been cancelled."
    )
  elif event_type == "APPOINTMENT_RESCHEDULED":
    message = (
      f"Email/SMS to {user_email}: Your appointment with {doctor_name} "
      f"has been rescheduled to {slot_start}."
    )
  else:
    message = f"Notification for event {event_type}"

  logger.info("Notification content: %s", message)
  time.sleep(NOTIFICATION_DELAY_SECONDS)
  return message


def process_event(event: dict) -> None:
  appointment_id = event.get("appointmentId")
  if not appointment_id:
    logger.warning("Skipping event without appointmentId: %s", event)
    return

  logger.info("Processing %s for appointment %s", event.get("eventType"), appointment_id)

  try:
    update_notification_status(
      appointment_id,
      "PROCESSING",
      "Python worker started processing notification event",
    )

    notification_message = send_notification(event)

    update_notification_status(
      appointment_id,
      "SENT",
      f"Notification delivered successfully. {notification_message}",
    )
    logger.info("Completed notification for appointment %s", appointment_id)
  except Exception as exc:
    logger.exception("Failed to process appointment %s", appointment_id)
    try:
      update_notification_status(
        appointment_id,
        "FAILED",
        f"Notification failed: {exc}",
      )
    except Exception:
      logger.exception("Could not report failure for appointment %s", appointment_id)


def create_consumer() -> KafkaConsumer:
  return KafkaConsumer(
    KAFKA_TOPIC,
    bootstrap_servers=KAFKA_BOOTSTRAP.split(","),
    group_id="notification-worker",
    auto_offset_reset="earliest",
    enable_auto_commit=True,
    value_deserializer=lambda raw: json.loads(raw.decode("utf-8")),
  )


def wait_for_kafka(max_attempts: int = 30) -> KafkaConsumer:
  for attempt in range(1, max_attempts + 1):
    try:
      consumer = create_consumer()
      logger.info("Connected to Kafka at %s", KAFKA_BOOTSTRAP)
      return consumer
    except NoBrokersAvailable:
      logger.info("Waiting for Kafka (%s/%s)...", attempt, max_attempts)
      time.sleep(2)
  raise RuntimeError("Kafka is not available")


def main() -> None:
  logger.info("Starting notification worker")
  consumer = wait_for_kafka()

  for message in consumer:
    try:
      process_event(message.value)
    except Exception:
      logger.exception("Unhandled error while processing message")


if __name__ == "__main__":
  main()
