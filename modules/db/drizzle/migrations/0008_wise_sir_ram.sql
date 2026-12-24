CREATE TABLE "lists" (
	"slug" text PRIMARY KEY NOT NULL,
	"name" text NOT NULL,
	"licence" text NOT NULL,
	"attribution" text NOT NULL,
	"source_date" text NOT NULL,
	"enabled" boolean DEFAULT true NOT NULL,
	"created_at" timestamp with time zone DEFAULT now() NOT NULL,
	"updated_at" timestamp with time zone DEFAULT now() NOT NULL
);
--> statement-breakpoint
INSERT INTO "lists" ("slug", "name", "licence", "attribution", "source_date")
SELECT 'proposals', 'Propositions des membres', 'CC BY-SA', 'Member proposal approved by instance admin (ADR-001).',
	coalesce(max("source_date"), to_char(now() AT TIME ZONE 'UTC', 'YYYY-MM-DD'))
FROM "list_entries" WHERE "source" = 'proposal';--> statement-breakpoint
INSERT INTO "lists" ("slug", "name", "licence", "attribution", "source_date")
SELECT 'fr-premium-0892', 'Numéros surtaxés 0892', 'Licence Ouverte 2.0, redistribuée en CC BY-SA', 'Derived from ARCEP MAJNUM (Ressources en numérotation téléphonique) — Licence Ouverte 2.0. Source: https://www.data.gouv.fr/datasets/ressources-en-numerotation-telephonique',
	coalesce(max("source_date"), to_char(now() AT TIME ZONE 'UTC', 'YYYY-MM-DD'))
FROM "list_entries" WHERE "source" <> 'proposal';--> statement-breakpoint
ALTER TABLE "list_entries" DROP CONSTRAINT "list_entries_pattern_unique";--> statement-breakpoint
ALTER TABLE "list_entries" ADD COLUMN "list_slug" text;--> statement-breakpoint
UPDATE "list_entries" SET "list_slug" = CASE WHEN "source" = 'proposal' THEN 'proposals' ELSE 'fr-premium-0892' END;--> statement-breakpoint
ALTER TABLE "list_entries" ALTER COLUMN "list_slug" SET NOT NULL;--> statement-breakpoint
ALTER TABLE "list_entries" ADD CONSTRAINT "list_entries_list_slug_lists_slug_fk" FOREIGN KEY ("list_slug") REFERENCES "public"."lists"("slug") ON DELETE no action ON UPDATE no action;--> statement-breakpoint
ALTER TABLE "list_entries" ADD CONSTRAINT "list_entries_list_slug_pattern_unique" UNIQUE("list_slug","pattern");
