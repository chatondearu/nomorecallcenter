CREATE TABLE "number_reveals" (
	"id" uuid PRIMARY KEY DEFAULT gen_random_uuid() NOT NULL,
	"admin_user_id" uuid,
	"event_id" uuid NOT NULL,
	"member_user_id" uuid,
	"prefix" text,
	"revealed_at" timestamp with time zone DEFAULT now() NOT NULL
);
--> statement-breakpoint
ALTER TABLE "number_reveals" ADD CONSTRAINT "number_reveals_admin_user_id_users_id_fk" FOREIGN KEY ("admin_user_id") REFERENCES "auth"."users"("id") ON DELETE set null ON UPDATE no action;--> statement-breakpoint
ALTER TABLE "number_reveals" ADD CONSTRAINT "number_reveals_member_user_id_users_id_fk" FOREIGN KEY ("member_user_id") REFERENCES "auth"."users"("id") ON DELETE set null ON UPDATE no action;--> statement-breakpoint
CREATE INDEX "number_reveals_event_idx" ON "number_reveals" USING btree ("event_id");--> statement-breakpoint
CREATE INDEX "number_reveals_revealed_idx" ON "number_reveals" USING btree ("revealed_at");