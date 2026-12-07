# Sewing machine maintenance hours

The next hour-based service threshold is calculated from the hour-meter reading recorded when the service was performed:

`next due hours = operating hours at service + maintenance interval`

A manually entered next threshold is retained only when it is finite and greater than the recorded service hours. Otherwise the calculated threshold is used. This prevents a later current hour-meter reading from shifting the maintenance schedule for a historical service record.

The machine profile and maintenance history remain stored in the existing settings payload; this change does not alter the database schema or reset user data.
